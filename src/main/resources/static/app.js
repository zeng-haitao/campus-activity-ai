// 页面逻辑：加载列表、提交表单、处理反馈
const form = document.getElementById('planForm');
const messageBox = document.getElementById('message');
const planList = document.getElementById('planList');
const submitBtn = document.getElementById('submitBtn');

function escapeHtml(value) {
    if (value === null || value === undefined) {
        return '';
    }
    return String(value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}

function showMessage(text, type) {
    messageBox.textContent = text;
    messageBox.className = 'message ' + type;
    messageBox.hidden = false;
}

async function loadList() {
    planList.innerHTML = '<p class="hint">加载中...</p>';
    try {
        const res = await fetch('/api/plans');
        const plans = await res.json();
        if (!Array.isArray(plans) || plans.length === 0) {
            planList.innerHTML = '<p class="hint">暂无方案，点击左侧表单新建第一条。</p>';
            return;
        }
        planList.innerHTML = plans.map(function (p) {
            return '<div class="plan-item">'
                + '<div class="plan-title">' + escapeHtml(p.title) + '</div>'
                + '<div class="plan-meta">' + escapeHtml(p.activityType)
                + ' · ' + escapeHtml(p.participantCount) + '人 · '
                + escapeHtml(p.durationMinutes) + '分钟 · ¥' + escapeHtml(p.budgetLimit)
                + '</div><span class="tag">' + escapeHtml(p.status) + '</span></div>';
        }).join('');
    } catch (e) {
        planList.innerHTML = '<p class="hint error">列表读取失败，请稍后重试。</p>';
    }
}

form.addEventListener('submit', async function (event) {
    event.preventDefault();
    messageBox.hidden = true;
    submitBtn.disabled = true;
    submitBtn.textContent = '保存中...';

    const formData = new FormData(form);
    const payload = {
        activityType: formData.get('activityType'),
        title: formData.get('title'),
        participantCount: Number(formData.get('participantCount')),
        durationMinutes: Number(formData.get('durationMinutes')),
        budgetLimit: Number(formData.get('budgetLimit')),
        location: formData.get('location'),
        specialRequirement: formData.get('specialRequirement')
    };

    try {
        const res = await fetch('/api/plans', {
            method: 'POST',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (res.ok) {
            showMessage('保存成功，方案编号 ' + data.id, 'success');
            form.reset();
            loadList();
        } else if (res.status === 400 && data.fields) {
            const details = Object.values(data.fields).join('；');
            showMessage('输入有误：' + details, 'error');
        } else {
            showMessage(data.message || '保存失败', 'error');
        }
    } catch (e) {
        showMessage('网络异常，请稍后重试', 'error');
    } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = '保存方案';
    }
});

loadList();
