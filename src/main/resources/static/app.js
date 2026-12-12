// 页面逻辑：加载列表、新建/编辑提交、处理反馈
const form = document.getElementById('planForm');
const messageBox = document.getElementById('message');
const planList = document.getElementById('planList');
const submitBtn = document.getElementById('submitBtn');
const cancelBtn = document.getElementById('cancelBtn');
const formHeading = document.getElementById('formHeading');

// 当前正在编辑的方案 id，null 表示新建模式
let editingId = null;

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

function enterCreateMode() {
    editingId = null;
    form.reset();
    formHeading.textContent = '新建活动方案';
    submitBtn.textContent = '保存方案';
    cancelBtn.hidden = true;
    messageBox.hidden = true;
}

async function startEdit(id) {
    try {
        const res = await fetch('/api/plans/' + id);
        if (!res.ok) {
            showMessage('方案读取失败', 'error');
            return;
        }
        const p = await res.json();
        editingId = id;
        form.activityType.value = p.activityType;
        form.title.value = p.title;
        form.participantCount.value = p.participantCount;
        form.durationMinutes.value = p.durationMinutes;
        form.budgetLimit.value = p.budgetLimit;
        form.location.value = p.location || '';
        form.specialRequirement.value = p.specialRequirement || '';
        formHeading.textContent = '编辑活动方案（编号 ' + id + '）';
        submitBtn.textContent = '更新方案';
        cancelBtn.hidden = false;
        messageBox.hidden = true;
        window.scrollTo({top: 0, behavior: 'smooth'});
    } catch (e) {
        showMessage('网络异常，请稍后重试', 'error');
    }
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
                + '</div><span class="tag">' + escapeHtml(p.status) + '</span>'
                + '<button type="button" class="btn-edit" data-id="' + p.id + '">编辑</button>'
                + '</div>';
        }).join('');
        document.querySelectorAll('.btn-edit').forEach(function (btn) {
            btn.addEventListener('click', function () {
                startEdit(Number(btn.dataset.id));
            });
        });
    } catch (e) {
        planList.innerHTML = '<p class="hint error">列表读取失败，请稍后重试。</p>';
    }
}

cancelBtn.addEventListener('click', enterCreateMode);

form.addEventListener('submit', async function (event) {
    event.preventDefault();
    messageBox.hidden = true;
    submitBtn.disabled = true;
    submitBtn.textContent = editingId ? '更新中...' : '保存中...';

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

    const url = editingId ? '/api/plans/' + editingId : '/api/plans';
    const method = editingId ? 'PUT' : 'POST';

    try {
        const res = await fetch(url, {
            method: method,
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (res.ok) {
            showMessage(editingId ? '更新成功' : '保存成功，方案编号 ' + data.id, 'success');
            enterCreateMode();
            loadList();
        } else if (res.status === 400 && data.fields) {
            const details = Object.values(data.fields).join('；');
            showMessage('输入有误：' + details, 'error');
        } else {
            showMessage(data.message || '操作失败', 'error');
        }
    } catch (e) {
        showMessage('网络异常，请稍后重试', 'error');
    } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = editingId ? '更新方案' : '保存方案';
    }
});

loadList();
