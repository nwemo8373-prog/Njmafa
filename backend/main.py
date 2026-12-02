import os
import shutil
import subprocess
import uuid
from pathlib import Path
from typing import Dict

from fastapi import BackgroundTasks, FastAPI, File, Form, HTTPException, UploadFile
from fastapi.responses import FileResponse

app = FastAPI(title="NAJM MUSIC Cloud Demucs Stem Separator", version="1.0.0")

WORK_DIR = Path(os.environ.get("NAJM_WORK_DIR", "/tmp/najm_stems"))
WORK_DIR.mkdir(parents=True, exist_ok=True)

JOBS: Dict[str, dict] = {}


def run_demucs_job(job_id: str, input_path: Path, quality: str) -> None:
    job_dir = WORK_DIR / job_id
    out_dir = job_dir / "separated"
    out_dir.mkdir(parents=True, exist_ok=True)

    try:
        JOBS[job_id]["status"] = "running"
        JOBS[job_id]["progress"] = 0.2
        JOBS[job_id]["message"] = "Running HTDemucs stem separation..."

        shifts = "2" if quality == "studio" else "0"
        cmd = [
            "python3", "-m", "demucs",
            "-n", "htdemucs",
            "--shifts", shifts,
            "-o", str(out_dir),
            str(input_path),
        ]
        proc = subprocess.run(cmd, capture_output=True, text=True)
        if proc.returncode != 0:
            raise RuntimeError(proc.stderr or "Demucs execution failed")

        JOBS[job_id]["progress"] = 0.85
        JOBS[job_id]["message"] = "Packaging stems & synthesizing instrumental mix..."

        stem_root = next((out_dir / "htdemucs").iterdir(), None)
        if stem_root is None:
            raise RuntimeError("No Demucs output directory produced")

        available = []
        for stem_name in ("vocals", "drums", "bass", "other"):
            candidate = stem_root / f"{stem_name}.wav"
            if candidate.exists():
                shutil.copy2(candidate, job_dir / f"{stem_name}.wav")
                available.append(stem_name)

        # Build instrumental.wav by mixing drums + bass + other using ffmpeg if present
        drums = job_dir / "drums.wav"
        bass = job_dir / "bass.wav"
        other = job_dir / "other.wav"
        instr = job_dir / "instrumental.wav"
        if drums.exists() and bass.exists() and other.exists():
            ff = subprocess.run(
                [
                    "ffmpeg", "-y",
                    "-i", str(drums), "-i", str(bass), "-i", str(other),
                    "-filter_complex", "amix=inputs=3:duration=longest:normalize=0",
                    str(instr),
                ],
                capture_output=True,
                text=True,
            )
            if ff.returncode == 0 and instr.exists():
                available.append("instrumental")

        JOBS[job_id]["status"] = "completed"
        JOBS[job_id]["progress"] = 1.0
        JOBS[job_id]["message"] = "Stem separation complete."
        JOBS[job_id]["available_stems"] = available
    except Exception as exc:
        JOBS[job_id]["status"] = "failed"
        JOBS[job_id]["progress"] = 0.0
        JOBS[job_id]["message"] = str(exc)
    finally:
        if input_path.exists():
            input_path.unlink(missing_ok=True)


@app.post("/api/v1/stems/separate")
async def separate_audio(
    background_tasks: BackgroundTasks,
    audio: UploadFile = File(...),
    quality: str = Form("balanced"),
):
    job_id = str(uuid.uuid4())[:12]
    job_dir = WORK_DIR / job_id
    job_dir.mkdir(parents=True, exist_ok=True)
    input_path = job_dir / (audio.filename or "input.audio")

    with input_path.open("wb") as f:
        shutil.copyfileobj(audio.file, f)

    JOBS[job_id] = {
        "job_id": job_id,
        "status": "queued",
        "progress": 0.05,
        "message": "Queued for Demucs processing...",
        "available_stems": [],
    }
    background_tasks.add_task(run_demucs_job, job_id, input_path, quality)
    return {"job_id": job_id, "status": "queued"}


@app.get("/api/v1/stems/status/{job_id}")
async def get_status(job_id: str):
    if job_id not in JOBS:
        raise HTTPException(status_code=404, detail="Job not found")
    return JOBS[job_id]


@app.get("/api/v1/stems/download/{job_id}/{stem}")
async def download_stem(job_id: str, stem: str):
    if stem not in {"vocals", "instrumental", "drums", "bass", "other"}:
        raise HTTPException(status_code=400, detail="Invalid stem name")
    file_path = WORK_DIR / job_id / f"{stem}.wav"
    if not file_path.exists():
        raise HTTPException(status_code=404, detail="Stem file not ready")
    return FileResponse(path=str(file_path), media_type="audio/wav", filename=f"{stem}.wav")
