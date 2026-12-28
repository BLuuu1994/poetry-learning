/* 教师视频上传（XHR 真实进度）、管理操作二次确认、课程视频断点续播与进度上报 */
(function () {
    'use strict';

    // 1. 通用二次确认
    document.addEventListener('submit', function (e) {
        var form = e.target;
        if (!(form instanceof HTMLFormElement)) return;
        if (form.dataset.confirm && !window.confirm(form.dataset.confirm)) {
            e.preventDefault();
            e.stopImmediatePropagation();
        }
    }, true);

    // 2. 删除课程：输入课程完整标题二次确认
    document.querySelectorAll('.js-confirm-title-form').forEach(function (form) {
        form.addEventListener('submit', function (e) {
            var title = form.getAttribute('data-title') || '';
            if (!window.confirm('删除后课程的讲义、评论和已上传视频文件将被清理，确定继续吗？')) {
                e.preventDefault();
                return;
            }
            var inputTitle = window.prompt('请输入课程完整标题以确认删除：\n' + title, '');
            if (inputTitle === null || inputTitle.trim() !== title) {
                window.alert('标题输入不匹配，已取消删除。');
                e.preventDefault();
                return;
            }
            form.querySelector('input[name="confirmTitle"]').value = inputTitle.trim();
        });
    });

    // 3. AJAX 媒体上传（仅教师课程编辑页）
    var courseForm = document.getElementById('courseForm');
    var activeUploads = 0;

    function getCsrf() {
        var meta = document.querySelector('meta[name="csrf-token"]');
        if (meta && meta.content) return meta.content;
        var hidden = document.querySelector('input[name="_csrf"]');
        return hidden ? hidden.value : '';
    }

    function initUploadBoxes() {
        var boxes = document.querySelectorAll('.upload-box[data-upload-box]');
        boxes.forEach(function (box) {
            var bizType = box.getAttribute('data-upload-box');
            var input = box.querySelector('input[type="file"]');
            var barOuter = box.querySelector('.progress-bar-outer');
            var barInner = box.querySelector('.progress-bar-inner');
            var statusEl = box.querySelector('.upload-status');
            if (!input) return;

            input.addEventListener('change', function () {
                var file = input.files && input.files[0];
                if (!file) return;
                // 前端即时预检，失败原因一目了然（服务端仍会二次强制校验）
                if (bizType === 'VIDEO' && file.size > 80 * 1024 * 1024) {
                    statusEl.className = 'upload-status err';
                    statusEl.textContent = '上传失败：视频大小超过上限（最大 80MB），当前文件约 ' + (file.size / 1048576).toFixed(1) + 'MB，请压缩后重新上传。';
                    input.value = '';
                    return;
                }
                statusEl.className = 'upload-status';
                statusEl.textContent = '正在上传：' + file.name + '（' + (file.size / 1048576).toFixed(2) + ' MB）...';
                barOuter.style.display = 'block';
                barInner.style.width = '0%';

                var ctx = (document.body.getAttribute('data-ctx') || '');
                var xhr = new XMLHttpRequest();
                activeUploads++;
                xhr.open('POST', ctx + '/teacher/upload?bizType=' + encodeURIComponent(bizType));
                xhr.setRequestHeader('X-CSRF-Token', getCsrf());
                xhr.setRequestHeader('X-Requested-With', 'XMLHttpRequest');
                xhr.setRequestHeader('Accept', 'application/json');

                xhr.upload.onprogress = function (ev) {
                    if (ev.lengthComputable) {
                        var pct = Math.round(ev.loaded * 100 / ev.total);
                        barInner.style.width = pct + '%';
                        statusEl.textContent = '正在上传 ' + file.name + '：' + pct + '%（' +
                            (ev.loaded / 1048576).toFixed(1) + ' / ' + (ev.total / 1048576).toFixed(1) + ' MB）';
                    }
                };

                xhr.onload = function () {
                    activeUploads = Math.max(0, activeUploads - 1);
                    var data = null;
                    try { data = JSON.parse(xhr.responseText); } catch (err) { data = null; }
                    if (xhr.status === 200 && data && data.ok) {
                        barInner.style.width = '100%';
                        statusEl.className = 'upload-status ok';
                        statusEl.textContent = '已上传完成：' + data.name + '（' + data.sizeText + '）。' + data.message;
                        var hiddenId = bizType === 'VIDEO' ? 'videoAttachmentId' : (bizType === 'AUDIO' ? 'audioAttachmentId' : 'coverAttachmentId');
                        var field = document.getElementById(hiddenId);
                        if (field) field.value = data.attachmentId;
                        if (bizType === 'VIDEO') {
                            var preview = document.getElementById('videoPreview');
                            if (preview) {
                                preview.src = ctx + data.url;
                                preview.style.display = 'block';
                                preview.onloadedmetadata = function () {
                                    if (preview.duration && isFinite(preview.duration)) {
                                        var durField = document.getElementById('durationSec');
                                        if (durField && (!durField.value || durField.value === '0')) {
                                            durField.value = Math.round(preview.duration);
                                        }
                                    }
                                };
                            }
                        }
                    } else {
                        barInner.style.width = '0%';
                        statusEl.className = 'upload-status err';
                        statusEl.textContent = '上传失败：' + (data && data.message ? data.message : ('服务器返回错误（HTTP ' + xhr.status + '）'));
                    }
                };

                xhr.onerror = function () {
                    activeUploads = Math.max(0, activeUploads - 1);
                    statusEl.className = 'upload-status err';
                    statusEl.textContent = '上传失败：网络连接中断或请求被服务器拒绝，请检查网络与文件大小后重试。';
                };

                var fd = new FormData();
                fd.append('file', file);
                xhr.send(fd);
            });
        });
    }

    if (courseForm) {
        initUploadBoxes();

        // 关联诗文：已选池 + 搜索多选合并
        var init = window.COURSE_EDIT_INIT || { existingIds: [], ctx: '', csrf: '' };
        var selectedSet = {};
        (init.existingIds || []).forEach(function (id) { selectedSet[String(id)] = true; });

        function syncPoemInputs() {
            var container = document.getElementById('poemHiddenInputs');
            var csvInput = document.getElementById('poemIdsCsv');
            if (!container) return;
            container.innerHTML = '';
            var ids = Object.keys(selectedSet).filter(function (k) { return selectedSet[k]; });
            ids.forEach(function (id) {
                var inp = document.createElement('input');
                inp.type = 'hidden';
                inp.name = 'poemIds';
                inp.value = id;
                container.appendChild(inp);
            });
            if (csvInput) csvInput.value = ids.join(',');
        }

        document.querySelectorAll('.candidate-poem-cb').forEach(function (cb) {
            cb.checked = !!selectedSet[cb.value];
            cb.addEventListener('change', function () {
                if (cb.checked) selectedSet[cb.value] = true; else delete selectedSet[cb.value];
                syncPoemInputs();
            });
        });
        syncPoemInputs();

        var searchBtn = document.getElementById('searchPoemBtn');
        if (searchBtn) {
            searchBtn.addEventListener('click', function () {
                syncPoemInputs();
                var kw = document.getElementById('poemKeywordInput').value.trim();
                var ids = Object.keys(selectedSet).join(',');
                var ctx = (document.body.getAttribute('data-ctx') || '');
                var cid = courseForm.querySelector('input[name="id"]').value;
                window.location.href = ctx + '/teacher/edit?id=' + encodeURIComponent(cid) +
                    '&poemKeyword=' + encodeURIComponent(kw) + '&keepIds=' + encodeURIComponent(ids);
            });
        }

        var modeInput = document.getElementById('submitMode');
        courseForm.querySelectorAll('button[type="submit"][data-mode]').forEach(function (btn) {
            btn.addEventListener('click', function () {
                modeInput.value = btn.getAttribute('data-mode');
            });
        });

        courseForm.addEventListener('submit', function (e) {
            if (activeUploads > 0) {
                e.preventDefault();
                document.getElementById('uploadBlockHint').textContent = '文件正在上传中，请等待进度条完成后再保存课程。';
                return;
            }
            var mode = modeInput ? modeInput.value : 'draft';
            var typeEl = document.getElementById('type');
            var isVideo = typeEl && typeEl.value === 'VIDEO';
            if (mode === 'publish' && isVideo) {
                var vidField = document.getElementById('videoAttachmentId');
                var preview = document.getElementById('videoPreview');
                var hasExisting = preview && preview.getAttribute('src') && preview.getAttribute('src').length > 1;
                if ((!vidField || !vidField.value) && !hasExisting) {
                    e.preventDefault();
                    document.getElementById('uploadBlockHint').textContent = '视频课程提交审核前请先选择并上传课程视频文件。';
                }
            }
            if (activeUploads === 0 && document.getElementById('uploadBlockHint')) {
                document.getElementById('uploadBlockHint').textContent = '';
            }
        });
    }

    // 4. 前台课程视频播放器：断点续播 + 定期上报学习进度
    var player = document.getElementById('courseVideoPlayer');
    if (player) {
        var courseId = player.getAttribute('data-course-id');
        var lsKey = 'gsw_video_pos_' + courseId;
        var lastSent = 0;

        function restorePosition() {
            try {
                var saved = parseInt(localStorage.getItem(lsKey) || '0', 10);
                var serverPos = parseInt(player.getAttribute('data-position') || '0', 10);
                var target = Math.max(saved || 0, serverPos || 0);
                if (target > 5 && player.duration && target < player.duration - 10) {
                    player.currentTime = target;
                }
            } catch (e) {}
        }

        player.addEventListener('loadedmetadata', restorePosition);
        player.addEventListener('timeupdate', function () {
            var now = Date.now();
            try {
                if (Math.floor(player.currentTime) % 5 === 0) localStorage.setItem(lsKey, String(Math.floor(player.currentTime)));
            } catch (e) {}
            if (now - lastSent < 12000) return;
            lastSent = now;
            var ctx = (document.body.getAttribute('data-ctx') || '');
            var body = 'courseId=' + encodeURIComponent(courseId) +
                '&position=' + encodeURIComponent(Math.floor(player.currentTime)) +
                '&duration=' + encodeURIComponent(Math.floor(player.duration || 0));
            fetch(ctx + '/learning', {
                method: 'POST',
                credentials: 'same-origin',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                    'X-CSRF-Token': getCsrf()
                },
                body: body
            }).catch(function () {});
        });
    }
})();
