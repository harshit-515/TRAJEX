// The server enforces the limit. This timer only explains when to retry.
export function createRetryTimer(submit, status) {
    let timer;
    let deadline = 0;
    const original = submit.textContent;

    function tick() {
        const left = Math.max(0, Math.ceil((deadline - Date.now()) / 1000));
        if (!left) {
            clearInterval(timer);
            deadline = 0;
            submit.disabled = false;
            submit.textContent = original;
            status.hidden = true;
            status.replaceChildren();
            status.removeAttribute('data-state');
            return;
        }
        submit.disabled = true;
        const time = Math.floor(left / 60) + ':' + String(left % 60).padStart(2, '0');
        submit.textContent = 'Try again in ' + time;
    }

    return {
        active() {
            if (deadline && Date.now() >= deadline) tick();
            return deadline !== 0;
        },
        start(seconds, showError) {
            if (!Number.isSafeInteger(seconds) || seconds < 1) {
                showError('Too many requests. Please try again later.');
                return;
            }
            clearInterval(timer);
            deadline = Date.now() + seconds * 1000;
            showError('Too many requests. Please wait before submitting again.');
            tick();
            timer = setInterval(tick, 1000);
        }
    };
}
