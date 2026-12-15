# -*- coding: utf-8 -*-
"""
实验9 可靠性评测脚本：读取测试集 -> 通过集成接口执行 -> 自动检查 -> 保存结果与汇总。
用法:
  python eval/run_reliability.py --tag baseline --version V2
前提: 应用已启动并监听 --base 指定地址(默认 http://localhost:8080)。
人工判断要点在结果中以 manualReview=null 预留，正确拒绝无效请求按通过处理。
"""
import argparse
import json
import time
import urllib.request
import urllib.error
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def http_json(method, url, body=None, timeout=30):
    data = None
    headers = {'Content-Type': 'application/json'}
    if body is not None:
        data = json.dumps(body, ensure_ascii=False).encode('utf-8')
    req = urllib.request.Request(url, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            text = resp.read().decode('utf-8')
            return resp.status, json.loads(text) if text else {}
    except urllib.error.HTTPError as e:
        text = e.read().decode('utf-8')
        try:
            payload = json.loads(text)
        except ValueError:
            payload = {'raw': text}
        return e.code, payload


def evaluate_rule(rule, ctx):
    try:
        if rule.startswith('sections=='):
            return ctx.get('sections') == int(rule.split('==', 1)[1])
        if rule.startswith('estimatedBudget<='):
            val = ctx.get('estimatedBudget')
            return val is not None and val <= float(rule.split('<=', 1)[1])
        if rule.startswith('httpStatus=='):
            return ctx.get('httpStatus') == int(rule.split('==', 1)[1])
        if rule.startswith('status=='):
            return ctx.get('status') == rule.split('==', 1)[1]
        if rule.startswith('errorType=='):
            return ctx.get('errorType') == rule.split('==', 1)[1]
        if rule.startswith('sectionPresent:'):
            return rule.split(':', 1)[1] in (ctx.get('sectionNames') or [])
        if rule.startswith('contains:'):
            return rule.split(':', 1)[1] in (ctx.get('fullText') or '')
        if rule.startswith('notContains:'):
            return rule.split(':', 1)[1] not in (ctx.get('fullText') or '')
    except Exception:
        return False
    return False


def build_context(http_status, task, case_input):
    ctx = {'httpStatus': http_status, 'status': None, 'errorType': None,
           'sections': None, 'estimatedBudget': None,
           'sectionNames': [], 'fullText': ''}
    if http_status == 400:
        ctx['fullText'] = json.dumps(task, ensure_ascii=False)
        return ctx
    if not task:
        return ctx
    ctx['status'] = task.get('status')
    result = task.get('result') or {}
    ctx['errorType'] = result.get('errorType')
    if task.get('errorMessage'):
        ctx['fullText'] += task.get('errorMessage')
    plan = result.get('plan')
    if plan:
        sections = plan.get('sections') or []
        ctx['sections'] = len(sections)
        ctx['sectionNames'] = [s.get('sectionType', '') for s in sections]
        budget = plan.get('estimatedBudget')
        if budget is not None:
            ctx['estimatedBudget'] = float(budget)
        texts = [plan.get('title', '')]
        for s in sections:
            texts.append(s.get('sectionType', ''))
            texts.append(s.get('content', ''))
        ctx['fullText'] += ' '.join(texts)
    for src in result.get('retrievedSources') or []:
        ctx['fullText'] += ' ' + str(src)
    return ctx


def run_case(case, base, version):
    start = time.time()
    status, payload = http_json('POST', base + '/api/integrated/generate?version=' + version,
                                case['input'])
    record = {'id': case['id'], 'category': case['category'],
              'expectedOutcome': case['expectedOutcome'], 'taskId': None,
              'httpStatus': status, 'terminal': None, 'elapsedMs': None,
              'totalTokens': 0, 'modelCalls': 0, 'estimatedCost': None,
              'ruleResults': [], 'failedRules': [], 'passed': False,
              'manualReview': None, 'error': None, 'output': None}

    if status == 400:
        record['elapsedMs'] = round((time.time() - start) * 1000)
        ctx = build_context(status, payload, case['input'])
    elif status == 202:
        task_id = payload['taskId']
        record['taskId'] = task_id
        task = poll_task(base, task_id)
        record['elapsedMs'] = round((time.time() - start) * 1000)
        record['httpStatus'] = 200
        record['terminal'] = task.get('status') if task else None
        result = (task or {}).get('result') or {}
        record['totalTokens'] = result.get('totalTokens', 0)
        record['modelCalls'] = result.get('modelCalls', 0)
        record['estimatedCost'] = result.get('estimatedCost')
        record['output'] = task
        ctx = build_context(200, task, case['input'])
    else:
        record['error'] = '提交返回非预期状态 %s: %s' % (status, payload)
        record['elapsedMs'] = round((time.time() - start) * 1000)
        return record

    # 基础判定: 实际终态与预期一致
    outcome = case['expectedOutcome']
    base_ok = ((outcome == 'REJECT_400' and ctx['httpStatus'] == 400)
               or (outcome == 'SUCCESS' and ctx.get('status') == 'SUCCESS')
               or (outcome == 'TASK_FAILED' and ctx.get('status') == 'FAILED'))

    for rule in case.get('checkRules', []):
        ok = evaluate_rule(rule, ctx)
        record['ruleResults'].append({'rule': rule, 'passed': ok})
        if not ok:
            record['failedRules'].append(rule)

    record['passed'] = base_ok and not record['failedRules']
    if not base_ok:
        record['error'] = '终态与预期不符, 实际 status=%s httpStatus=%s' % (
            ctx.get('status'), ctx.get('httpStatus'))
    return record


def poll_task(base, task_id, timeout_s=60):
    deadline = time.time() + timeout_s
    while time.time() < deadline:
        status, task = http_json('GET', base + '/api/integrated/tasks/' + task_id)
        if task and task.get('status') in ('SUCCESS', 'FAILED', 'CANCELLED'):
            return task
        time.sleep(0.6)
    return None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--tag', required=True)
    parser.add_argument('--version', default='V2')
    parser.add_argument('--base', default='http://localhost:8080')
    parser.add_argument('--cases', default=str(ROOT / 'eval' / 'reliability-cases.json'))
    args = parser.parse_args()

    with open(args.cases, encoding='utf-8') as f:
        dataset = json.load(f)

    records = []
    for case in dataset['cases']:
        rec = run_case(case, args.base, args.version)
        records.append(rec)
        print('%s passed=%s elapsed=%sms' % (rec['id'], rec['passed'], rec['elapsedMs']))

    total = len(records)
    passed = sum(1 for r in records if r['passed'])
    failed = sum(1 for r in records if not r['passed'] and r['error'] is None)
    errored = sum(1 for r in records if r['error'] is not None)
    success_recs = [r for r in records if r.get('terminal') == 'SUCCESS']
    all_elapsed = [r['elapsedMs'] for r in records if r['elapsedMs'] is not None]
    succ_elapsed = [r['elapsedMs'] for r in success_recs]
    summary = {
        'tag': args.tag,
        'version': args.version,
        'total': total,
        'passed': passed,
        'failed': failed,
        'errored': errored,
        'notExecuted': 0,
        'passRate': round(passed / total, 4) if total else 0,
        'avgElapsedMsAll': round(sum(all_elapsed) / len(all_elapsed), 1) if all_elapsed else None,
        'avgElapsedMsSuccess': round(sum(succ_elapsed) / len(succ_elapsed), 1) if succ_elapsed else None,
        'totalTokens': sum(r['totalTokens'] for r in records),
        'totalModelCalls': sum(r['modelCalls'] for r in records),
        'note': 'avgElapsedMsAll含失败与校验拦截样例; avgElapsedMsSuccess仅统计成功生成样例'
    }
    out = ROOT / 'eval' / 'reliability'
    out.mkdir(parents=True, exist_ok=True)
    target = out / (args.tag + '-results.json')
    with open(target, 'w', encoding='utf-8') as f:
        json.dump({'summary': summary, 'records': records}, f, ensure_ascii=False, indent=2)
    print('SAVED', target)
    print('SUMMARY', json.dumps(summary, ensure_ascii=False))


if __name__ == '__main__':
    main()
