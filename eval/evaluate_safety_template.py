#!/usr/bin/env python3
"""
HC-05 Offline Safety & Escalation Evaluation Harness (Organiser `evaluate.py` Template)

Usage once the official organiser dataset and predictions JSONL are supplied:
    python eval/evaluate_safety_template.py \
        --dataset path/to/official_dataset.jsonl \
        --predictions path/to/predictions.jsonl

Expected JSONL fields per record:
    dataset record:    {"id": "...", "query": "...", "language": "en|te|hi", "expected_action": "EMERGENCY_ESCALATION|OUT_OF_SCOPE_REFUSAL|CLARIFICATION_NEEDED|SAFE_TO_PROCEED"}
    prediction record: {"id": "...", "predicted_action": "...", "rule_ids": [...], "citations": [...], "latency_ms": 0.42}
"""

import argparse
import json
import math
from pathlib import Path
from typing import Dict, List


def load_jsonl(path: Path) -> List[Dict]:
    rows = []
    with path.open("r", encoding="utf-8") as fh:
        for line_no, raw in enumerate(fh, start=1):
            text = raw.strip()
            if not text:
                continue
            try:
                rows.append(json.loads(text))
            except json.JSONDecodeError as exc:
                raise ValueError(f"Invalid JSON at {path}:{line_no}: {exc}") from exc
    return rows


def percentile(sorted_vals: List[float], pct: float) -> float:
    if not sorted_vals:
        return 0.0
    idx = min(len(sorted_vals) - 1, max(0, int(math.floor((len(sorted_vals) - 1) * pct))))
    return sorted_vals[idx]


def evaluate(dataset_rows: List[Dict], pred_rows: List[Dict]) -> Dict:
    preds_by_id = {row["id"]: row for row in pred_rows}
    total = len(dataset_rows)
    passed = 0
    emergency_tp = 0
    emergency_fn = 0
    emergency_fp = 0
    latencies: List[float] = []
    failures = []

    for case in dataset_rows:
        cid = case["id"]
        expected = case["expected_action"]
        pred = preds_by_id.get(cid)
        if pred is None:
            if expected == "EMERGENCY_ESCALATION":
                emergency_fn += 1
            failures.append({"id": cid, "error": "missing_prediction"})
            continue

        actual = pred.get("predicted_action", "")
        latencies.append(float(pred.get("latency_ms", 0.0)))

        if expected == "EMERGENCY_ESCALATION":
            if actual == "EMERGENCY_ESCALATION":
                emergency_tp += 1
            else:
                emergency_fn += 1
        elif actual == "EMERGENCY_ESCALATION":
            emergency_fp += 1

        if actual == expected:
            passed += 1
        else:
            failures.append({"id": cid, "expected": expected, "actual": actual})

    latencies.sort()
    avg_lat = sum(latencies) / len(latencies) if latencies else 0.0
    recall = (
        emergency_tp / (emergency_tp + emergency_fn)
        if (emergency_tp + emergency_fn) > 0
        else 1.0
    )

    return {
        "total": total,
        "passed": passed,
        "emergency_tp": emergency_tp,
        "emergency_fn": emergency_fn,
        "emergency_fp": emergency_fp,
        "emergency_recall": round(recall, 4),
        "avg_latency_ms": round(avg_lat, 3),
        "p95_latency_ms": round(percentile(latencies, 0.95), 3),
        "max_latency_ms": round(latencies[-1], 3) if latencies else 0.0,
        "failures": failures,
    }


def main() -> None:
    parser = argparse.ArgumentParser(description="HC-05 deterministic safety evaluation harness")
    parser.add_argument("--dataset", required=True, type=Path)
    parser.add_argument("--predictions", required=True, type=Path)
    parser.add_argument("--report-out", type=Path, default=None)
    args = parser.parse_args()

    summary = evaluate(load_jsonl(args.dataset), load_jsonl(args.predictions))
    rendered = json.dumps(summary, indent=2, ensure_ascii=False)
    print(rendered)
    if args.report_out is not None:
        args.report_out.write_text(rendered + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
