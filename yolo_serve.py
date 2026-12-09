import time
import json
import os
import tempfile

from fastapi import FastAPI, UploadFile, File, WebSocket, WebSocketDisconnect
from fastapi.responses import JSONResponse, StreamingResponse
from fastapi.middleware.cors import CORSMiddleware
from ultralytics import YOLO
import cv2
import numpy as np
import io
import base64
from collections import Counter

app = FastAPI(title="YOLO26n 药丸瑕疵检测 API")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

MODEL_PATH = os.getenv("YOLO_MODEL_PATH", "models/best.pt")
model = YOLO(MODEL_PATH)

CLASS_NAMES = {0: "contamination", 1: "crack", 2: "good", 3: "bulge", 4: "deficiency", 5: "stab"}
CLASS_NAMES_INV = {v: k for k, v in CLASS_NAMES.items()}

CV_COLOR = {
    "good": (0, 255, 0),
    "contamination": (0, 165, 255),
    "crack": (0, 0, 255),
    "bulge": (147, 51, 234),
    "deficiency": (59, 130, 246),
    "stab": (236, 72, 153),
}


def calc_iou(a, b):
    xa, ya = max(a[0], b[0]), max(a[1], b[1])
    xb, yb = min(a[2], b[2]), min(a[3], b[3])
    inter = max(0, xb - xa) * max(0, yb - ya)
    area_a = (a[2] - a[0]) * (a[3] - a[1])
    area_b = (b[2] - b[0]) * (b[3] - b[1])
    return inter / (area_a + area_b - inter + 1e-6)


def draw_detections(image, detections):
    annotated = image.copy()
    if not detections:
        return annotated
    target_list = detections if isinstance(detections, list) else [detections]
    for det in target_list:
        try:
            if "bbox" in det: x1, y1, x2, y2 = det["bbox"]
            elif "last_bbox" in det: x1, y1, x2, y2 = det["last_bbox"]
            else: continue
            class_name = det.get("class_name", "unknown")
            conf = det.get("max_confidence", det.get("confidence", 0.0))
            color = CV_COLOR.get(class_name, (255, 0, 0))
            cv2.rectangle(annotated, (int(x1), int(y1)), (int(x2), int(y2)), color, 3)
            label = f"{class_name} {conf:.2f}"
            (lw, lh), _ = cv2.getTextSize(label, cv2.FONT_HERSHEY_SIMPLEX, 0.6, 2)
            cv2.rectangle(annotated, (int(x1), int(y1) - lh - 10), (int(x1) + lw, int(y1)), color, -1)
            cv2.putText(annotated, label, (int(x1), int(y1) - 5),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.6, (255, 255, 255), 2)
        except Exception:
            continue
    return annotated


class DetectionTracker:
    def __init__(self, iou_threshold=0.5, min_duration=0.4, max_miss=0.3):
        self.tracked_objects = {}
        self.next_id = 1
        self.iou_threshold = iou_threshold
        self.min_duration = min_duration
        self.max_miss = max_miss
        self.stable_objects = []
        self.target_class_votes = {}

    def update(self, detections):
        current_time = time.time()
        matched_ids = set()
        for det in detections:
            bbox, class_name, confidence = det["bbox"], det["class_name"], det["confidence"]
            matched = False
            for oid, odata in self.tracked_objects.items():
                if odata["class_name"] != class_name or oid in matched_ids:
                    continue
                if calc_iou(bbox, odata["last_bbox"]) > self.iou_threshold:
                    odata["last_bbox"] = bbox
                    odata["max_confidence"] = max(odata["max_confidence"], confidence)
                    odata["last_confidence"] = confidence
                    odata["last_seen"] = current_time
                    odata["misses"] = 0
                    matched_ids.add(oid)
                    if oid not in self.target_class_votes:
                        self.target_class_votes[oid] = {}
                    self.target_class_votes[oid][class_name] = self.target_class_votes[oid].get(class_name, 0) + 1
                    matched = True
                    break
            if not matched:
                tid = self.next_id
                self.tracked_objects[tid] = {
                    "class_name": class_name, "start_time": current_time,
                    "max_confidence": confidence, "last_bbox": bbox,
                    "last_confidence": confidence, "last_seen": current_time,
                    "misses": 0, "id": tid,
                }
                self.target_class_votes[tid] = {class_name: 1}
                self.next_id += 1
        for oid in self.tracked_objects:
            if oid not in matched_ids:
                self.tracked_objects[oid]["misses"] += 1
        self.tracked_objects = {k: v for k, v in self.tracked_objects.items()
                                if current_time - v["last_seen"] < self.max_miss}
        self.stable_objects = []
        for oid, obj in self.tracked_objects.items():
            duration = current_time - obj["start_time"]
            if duration >= self.min_duration:
                obj["duration"] = round(duration, 1)
                votes = self.target_class_votes.get(oid, {})
                if votes:
                    obj["class_name"] = max(votes, key=votes.get)
                self.stable_objects.append(obj)
        return self.stable_objects


COLORS = {0: (0, 165, 255), 1: (0, 0, 255), 2: (0, 255, 0), 3: (147, 51, 234), 4: (59, 130, 246), 5: (236, 72, 153)}


def nms(boxes, iou_thresh=0.5):
    if not boxes:
        return []
    boxes = sorted(boxes, key=lambda x: x["conf"], reverse=True)
    keep = []
    while boxes:
        best = boxes.pop(0)
        keep.append(best)
        boxes = [b for b in boxes if calc_iou(best["bbox"], b["bbox"]) < iou_thresh]
    return keep


def is_fully_visible_video(x, y, w, h, fw, fh):
    margin = 10
    return (x >= margin and y >= margin and
            x + w <= fw - margin and y + h <= fh - margin)


@app.post("/detect")
async def detect_pill(file: UploadFile = File(...)):
    try:
        image_data = await file.read()
        image_np = np.frombuffer(image_data, np.uint8)
        image = cv2.imdecode(image_np, cv2.IMREAD_COLOR)

        if image is None:
            return JSONResponse(
                content={"status": "error", "msg": "图片读取失败，请上传jpg/png格式图片"},
                status_code=400
            )

        results = model(
            image,
            imgsz=640,
            conf=0.15,
            iou=0.45,
            rect=True,
            verbose=True
        )

        detections = []
        annotated_image = image.copy()

        for result in results:
            for box in result.boxes:
                x1, y1, x2, y2 = box.xyxy[0].tolist()
                conf = box.conf[0].item()
                cls_id = int(box.cls[0].item())

                if cls_id not in CLASS_NAMES:
                    continue
                class_name = CLASS_NAMES[cls_id]

                detections.append({
                    "class_name": class_name,
                    "confidence": round(conf, 4),
                    "bbox": [round(x1, 2), round(y1, 2), round(x2, 2), round(y2, 2)]
                })

                color_map = {
                    "good": (0, 255, 0),
                    "contamination": (0, 165, 255),
                    "crack": (0, 0, 255),
                    "bulge": (147, 51, 234),
                    "deficiency": (59, 130, 246),
                    "stab": (236, 72, 153),
                }
                box_color = color_map.get(class_name, (255, 0, 0))

                cv2.rectangle(
                    annotated_image,
                    (int(x1), int(y1)),
                    (int(x2), int(y2)),
                    box_color,
                    3
                )

                label = f"{class_name} {conf:.2f}"
                (w, h), _ = cv2.getTextSize(label, cv2.FONT_HERSHEY_SIMPLEX, 0.6, 2)
                cv2.rectangle(
                    annotated_image,
                    (int(x1), int(y1) - 20),
                    (int(x1) + w, int(y1)),
                    box_color,
                    -1
                )

                cv2.putText(
                    annotated_image,
                    label,
                    (int(x1), int(y1) - 5),
                    cv2.FONT_HERSHEY_SIMPLEX,
                    0.6,
                    (255, 255, 255),
                    2
                )

        _, buffer = cv2.imencode('.jpg', annotated_image)
        image_base64 = base64.b64encode(buffer).decode('utf-8')

        return JSONResponse(content={
            "status": "success",
            "detections": detections,
            "total_count": len(detections),
            "flaw_count": len([d for d in detections if d["class_name"] != "good"]),
            "annotated_image": f"data:image/jpeg;base64,{image_base64}"
        })

    except Exception as e:
        print(f"❌ 检测出错：{str(e)}")
        return JSONResponse(
            content={"status": "error", "msg": f"检测失败：{str(e)}"},
            status_code=500
        )


@app.websocket("/ws/camera")
async def websocket_camera_endpoint(websocket: WebSocket):
    await websocket.accept()
    tracker = DetectionTracker(min_duration=0.5, iou_threshold=0.3)
    try:
        while True:
            data = await websocket.receive_text()
            json_data = json.loads(data)
            image_b64 = json_data.get("image", "")
            if not image_b64:
                continue
            if "," in image_b64:
                image_b64 = image_b64.split(",")[1]
            frame = cv2.imdecode(np.frombuffer(base64.b64decode(image_b64), np.uint8), cv2.IMREAD_COLOR)
            if frame is None:
                continue
            fh, fw = frame.shape[:2]
            results = model(frame, imgsz=1280, conf=0.1, iou=0.45, rect=True, verbose=False)
            raw_detections = []
            for box in results[0].boxes:
                x1, y1, x2, y2 = box.xyxy[0].tolist()
                conf = box.conf[0].item()
                cls_id = int(box.cls[0].item())
                if cls_id not in CLASS_NAMES:
                    continue
                x1, y1 = max(0, min(x1, fw - 1)), max(0, min(y1, fh - 1))
                x2, y2 = max(0, min(x2, fw - 1)), max(0, min(y2, fh - 1))
                if x2 - x1 < 1 or y2 - y1 < 1:
                    continue
                raw_detections.append({
                    "class_name": CLASS_NAMES[cls_id], "confidence": round(conf, 4),
                    "bbox": [round(x1, 2), round(y1, 2), round(x2, 2), round(y2, 2)],
                })
            stable_objects = tracker.update(raw_detections)
            best_target = None
            if stable_objects:
                best_target = max(stable_objects, key=lambda x: x.get("max_confidence", 0))
                best_target["confidence"] = round(best_target.get("max_confidence", 0), 4)
            if best_target and "last_bbox" in best_target:
                best_target["bbox"] = [round(c, 2) for c in best_target["last_bbox"]]
            final_detections = [best_target] if best_target else []
            annotated = draw_detections(frame, best_target)
            _, buf = cv2.imencode('.jpg', annotated, [int(cv2.IMWRITE_JPEG_QUALITY), 60])
            img_b64 = base64.b64encode(buf).decode('utf-8')
            await websocket.send_json({
                "status": "success", "detections": final_detections,
                "total_count": len(final_detections),
                "flaw_count": 1 if (best_target and best_target["class_name"] != "good") else 0,
                "annotated_image": f"data:image/jpeg;base64,{img_b64}",
                "best_target_info": best_target,
                "best_confidence": best_target["confidence"] if best_target else 0.0,
                "best_class_name": best_target["class_name"] if best_target else "",
            })
    except WebSocketDisconnect:
        pass
    except Exception as e:
        import traceback
        traceback.print_exc()


@app.post("/detect_video")
async def detect_video_endpoint(file: UploadFile = File(...)):
    suffix = ".mp4"
    with tempfile.NamedTemporaryFile(delete=False, suffix=suffix) as tmp:
        tmp.write(await file.read())
        tmp_path = tmp.name

    cap = cv2.VideoCapture(tmp_path)
    total_frames = int(cap.get(cv2.CAP_PROP_FRAME_COUNT))
    fps = cap.get(cv2.CAP_PROP_FPS)
    fw = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH))
    fh = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT))
    print(f"Video: {total_frames}frames {fps}fps {fw}x{fh}  model: {model.names}")

    output_path = tmp_path.replace(".mp4", "_detected.mp4")
    fourcc = cv2.VideoWriter_fourcc(*"mp4v")
    out = cv2.VideoWriter(output_path, fourcc, fps, (fw, fh))

    raw_detections = []

    def generate():
        import json as _json
        for frame_idx in range(total_frames):
            ret, frame = cap.read()
            if not ret:
                break

            results = model(frame, imgsz=1280, conf=0.25, iou=0.5, rect=True, verbose=False)

            candidates = []
            for box in results[0].boxes:
                x1, y1, x2, y2 = box.xyxy[0].tolist()
                conf = box.conf[0].item()
                cls_id = int(box.cls[0].item())
                if cls_id not in CLASS_NAMES:
                    continue
                if not is_fully_visible_video(int(x1), int(y1), int(x2 - x1), int(y2 - y1), fw, fh):
                    continue
                candidates.append({
                    "bbox": [x1, y1, x2, y2],
                    "conf": conf,
                    "cls_id": cls_id,
                    "cx": (x1 + x2) / 2,
                })

            detections = nms(candidates, iou_thresh=0.5)

            # 输出视频
            annotated_frame = frame.copy()
            for det in detections:
                x1, y1, x2, y2 = map(int, det["bbox"])
                cls_id = det["cls_id"]
                conf = det["conf"]
                color = COLORS.get(cls_id, (255, 255, 255))
                label = f"{CLASS_NAMES[cls_id]} {conf:.2f}"
                cv2.rectangle(annotated_frame, (x1, y1), (x2, y2), color, 2)
                (tw, th), _ = cv2.getTextSize(label, cv2.FONT_HERSHEY_SIMPLEX, 0.5, 1)
                cv2.rectangle(annotated_frame, (x1, y1 - th - 6), (x1 + tw + 4, y1), color, -1)
                cv2.putText(annotated_frame, label, (x1 + 2, y1 - 2),
                            cv2.FONT_HERSHEY_SIMPLEX, 0.5, (255, 255, 255), 1)

            cv2.putText(annotated_frame, f"Detect: {len(detections)}", (10, 48),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 255, 0), 2)
            out.write(annotated_frame)

            for det in detections:
                x1, y1, x2, y2 = map(int, det["bbox"])
                cls_id = det["cls_id"]
                conf = det["conf"]
                color = COLORS.get(cls_id, (255, 255, 255))
                label = f"{CLASS_NAMES[cls_id]} {conf:.2f}"
                single_img = frame.copy()
                cv2.rectangle(single_img, (x1, y1), (x2, y2), color, 2)
                (tw, th), _ = cv2.getTextSize(label, cv2.FONT_HERSHEY_SIMPLEX, 0.5, 1)
                cv2.rectangle(single_img, (x1, y1 - th - 6), (x1 + tw + 4, y1), color, -1)
                cv2.putText(single_img, label, (x1 + 2, y1 - 2),
                            cv2.FONT_HERSHEY_SIMPLEX, 0.5, (255, 255, 255), 1)
                cv2.putText(single_img, f"Detect: 1", (10, 48),
                            cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 255, 0), 2)
                _, buf = cv2.imencode('.jpg', single_img)
                single_b64 = base64.b64encode(buf).decode('utf-8')
                raw_detections.append({
                    "cls_id": cls_id, "conf": conf,
                    "bbox": [x1, y1, x2, y2], "cx": det["cx"],
                    "frame": frame_idx, "annotated_image": single_b64,
                })

            # SSE 推送进度
            progress = int((frame_idx + 1) / total_frames * 100)
            yield f"data: {_json.dumps({'progress': progress})}\n\n"

        cap.release()
        out.release()
        os.unlink(tmp_path)

        # 聚类
        SCROLL = 5
        groups = []
        for d in raw_detections:
            entry = d["frame"] + d["cx"] / SCROLL
            best_g, best_diff = -1, 50
            for gi, g in enumerate(groups):
                if g["cls_id"] != d["cls_id"]:
                    continue
                avg_entry = sum(x["entry"] for x in g["dets"]) / len(g["dets"])
                diff = abs(entry - avg_entry)
                if diff < best_diff:
                    best_diff, best_g = diff, gi
            d["entry"] = entry
            if best_g >= 0:
                groups[best_g]["dets"].append(d)
            else:
                groups.append({"cls_id": d["cls_id"], "dets": [d]})

        pills = []
        counts = Counter()
        for g in groups:
            if len(g["dets"]) < 10:
                continue
            best = max(g["dets"], key=lambda x: x["conf"])
            cn = CLASS_NAMES[g["cls_id"]]
            pills.append({
                "class_name": cn, "cls_id": g["cls_id"],
                "confidence": round(best["conf"], 4),
                "bbox": [round(c, 2) for c in best["bbox"]],
                "frame": best["frame"],
                "annotated_image": f"data:image/jpeg;base64,{best['annotated_image']}",
            })
            counts[cn] += 1
        pills.sort(key=lambda x: x["confidence"], reverse=True)

        # 最终结果
        result = _json.dumps({
            "status": "success", "pills": pills,
            "total_count": len(pills), "counts": dict(counts),
            "output_video": output_path,
        })
        yield f"data: {result}\n\n"

    return StreamingResponse(generate(), media_type="text/event-stream")


if __name__ == "__main__":
    import uvicorn

    uvicorn.run(app, host="0.0.0.0", port=8888)
