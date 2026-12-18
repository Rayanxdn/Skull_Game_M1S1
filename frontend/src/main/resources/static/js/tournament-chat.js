(() => {
    const chat = document.querySelector("[data-chat-url]");
    if (!chat) return;

    const url = chat.dataset.chatUrl;
    const messages = document.getElementById("chat-messages");
    const form = document.getElementById("chat-form");
    const input = document.getElementById("chat-input");
    const error = document.getElementById("chat-error");
    const button = form.querySelector("button");

    let lastSnapshot = null;
    let loading = false;
    let sending = false;

    async function refresh() {
        if (loading || document.hidden) return;
        loading = true;

        try {
            const response = await fetch(url, {
                cache: "no-store",
                headers: { "Accept": "application/json" }
            });

            if (!response.ok) throw new Error();

            const data = await response.json();
            const snapshot = JSON.stringify(data);

            if (snapshot === lastSnapshot) return;

            const nearBottom =
                messages.scrollHeight - messages.scrollTop
                - messages.clientHeight < 60;

            messages.replaceChildren();

            if (!data.length) {
                const empty = document.createElement("p");
                empty.className = "subtitle";
                empty.textContent = "Aucun message. Lance la discussion !";
                messages.append(empty);
            }

            data.forEach(message => {
                const row = document.createElement("div");
                row.className = "chat-message";

                const header = document.createElement("div");
                header.className = "chat-message-header";

                const name = document.createElement("strong");
                name.textContent = message.pseudo;

                const time = document.createElement("span");
                time.textContent = new Date(
                    message.createdAt
                ).toLocaleTimeString("fr-FR", {
                    hour: "2-digit",
                    minute: "2-digit"
                });

                const content = document.createElement("p");
                content.textContent = message.content;

                header.append(name, time);
                row.append(header, content);
                messages.append(row);
            });

            if (nearBottom || lastSnapshot === null) {
                messages.scrollTop = messages.scrollHeight;
            }

            lastSnapshot = snapshot;

        } catch {
            error.textContent = "Discussion indisponible.";
        } finally {
            loading = false;
        }
    }

    form.addEventListener("submit", async event => {
        event.preventDefault();

        const content = input.value.trim();

        if (!content || sending) return;

        sending = true;
        button.disabled = true;
        input.readOnly = true;
        error.textContent = "";

        try {
            const response = await fetch(url, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({ content })
            });

            if (!response.ok) throw new Error();

            input.value = "";
            await refresh();

        } catch {
            error.textContent = "Impossible d'envoyer le message.";
        } finally {
            sending = false;
            button.disabled = false;
            input.readOnly = false;
            input.focus();
        }
    });

    refresh();
    setInterval(refresh, 3000);
})();
