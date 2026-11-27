async function submitTopic() {
    const nameInput = document.getElementById('name');
    const descInput = document.getElementById('description');
    const responseBox = document.getElementById('responseBox');
    const button = document.querySelector('.forum-card .btn');

    const name = nameInput.value.trim();
    const description = descInput.value.trim();   // optional

    responseBox.className = 'response';
    responseBox.textContent = '';

    if (!name) {
        responseBox.textContent = 'Add a title for the topic.';
        responseBox.classList.add('error');
        nameInput.focus();
        return;
    }

    button.disabled = true;
    responseBox.textContent = 'Creating topic…';

    try {
        const response = await fetch('TopicService', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name, description })
        });

        if (!response.ok) {
            throw new Error('HTTP ' + response.status);
        }
        const result = await response.json();

        responseBox.textContent = result.message;
        responseBox.classList.add(result.success ? 'success' : 'error');

        if (result.success) {
            nameInput.value = '';
            descInput.value = '';
            setTimeout(() => {
                responseBox.textContent = '';
                responseBox.className = 'response';
            }, 3000);
        }
    } catch (error) {
        responseBox.textContent = 'Topic not created. Check your connection and try again.';
        responseBox.classList.add('error');
        console.error(error);
    } finally {
        button.disabled = false;
    }
}
