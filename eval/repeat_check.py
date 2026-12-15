# -*- coding: utf-8 -*-
"""
实验9 稳定性重复运行：对选定代表样例在同一版本上重复执行多次，
记录每次通过情况、终态、耗时、预估预算与模型调用次数，用于判断结果稳定性。
用法:
  python eval/repeat_check.py --tag stability-final --ids EC01 EC14 EC11 --repeat 3
"""
import argparse
import json
import sys
from pathlib import Path

EVAL_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(EVAL_DIR))
import run_reliability as rr  # noqa: E402


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--tag', required=True)
    parser.add_argument('--ids', nargs='+', required=True)
    parser.add_argument('--repeat', type=int, default=3)
    parser.add_argument('--version', default='V2')
    parser.add_argument('--base', default='http://localhost:8080')
    parser.add_argument('--cases', default=str(EVAL_DIR / 'reliability-cases.json'))
    args = parser.parse_args()

    dataset = json.load(open(args.cases, encoding='utf-8'))
    case_map = {c['id']: c for c in dataset['cases']}

    groups = []
    for cid in args.ids:
        case = case_map[cid]
        runs = []
        for n in range(args.repeat):
            rec = rr.run_case(case, args.base, args.version)
            budget = None
            if rec.get('output'):
                plan = (rec['output'].get('result') or {}).get('plan') or {}
                budget = plan.get('estimatedBudget')
            runs.append({
                'run': n + 1,
                'passed': rec['passed'],
                'terminal': rec['terminal'],
                'elapsedMs': rec['elapsedMs'],
                'estimatedBudget': budget,
                'modelCalls': rec['modelCalls'],
                'error': rec['error'],
            })
            print('%s #%d passed=%s terminal=%s elapsed=%sms budget=%s calls=%s' % (
                cid, n + 1, rec['passed'], rec['terminal'], rec['elapsedMs'],
                budget, rec['modelCalls']))
        passed_count = sum(1 for x in runs if x['passed'])
        elapsed_list = [x['elapsedMs'] for x in runs if x['elapsedMs'] is not None]
        groups.append({
            'id': cid,
            'category': case['category'],
            'repeat': args.repeat,
            'passedRuns': passed_count,
            'stable': passed_count == args.repeat,
            'minElapsedMs': min(elapsed_list) if elapsed_list else None,
            'maxElapsedMs': max(elapsed_list) if elapsed_list else None,
            'avgElapsedMs': round(sum(elapsed_list) / len(elapsed_list), 1) if elapsed_list else None,
            'runs': runs,
        })

    out = EVAL_DIR / 'reliability' / (args.tag + '-results.json')
    out.parent.mkdir(parents=True, exist_ok=True)
    json.dump({'tag': args.tag, 'groups': groups}, open(out, 'w', encoding='utf-8'),
              ensure_ascii=False, indent=2)
    print('SAVED', out)


if __name__ == '__main__':
    main()
