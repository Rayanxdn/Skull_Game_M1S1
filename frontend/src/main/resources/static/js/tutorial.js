(function () {
    "use strict";

    const TUTORIAL_STEPS = [
        {
            target: "#tutorial-hand",
            title: "Votre main de 4 disques",
            text: "Chaque joueur débute avec 3 fleurs et 1 crâne. Votre objectif : réussir 2 défis ou rester le dernier joueur non éliminé."
        },
        {
            target: "#tutorial-hand",
            title: "Poser un disque face cachée",
            text: "Au début de chaque manche, chacun pose un disque face cachée. Dans une vraie partie, cliquez directement sur une fleur ou sur votre crâne pour le poser."
        },
        {
            target: ".tutorial-screen .pile",
            title: "Les piles autour de la table",
            text: "Les disques des adversaires restent secrets. Observez combien de disques s'accumulent sur la table avant qu'une enchère ne démarre."
        },
        {
            target: "#tutorial-hub, #tutorial-actions",
            title: "Enchérir et surenchérir",
            text: "À votre tour, posez un disque ou annoncez combien de fleurs vous pensez pouvoir révéler. Si vous n'avez plus de disque en main, vous devez enchérir."
        },
        {
            target: "#tutorial-own-pile",
            title: "Le défi : votre pile en premier",
            text: "Le vainqueur de l'enchère retourne d'abord toute sa propre pile, puis les disques des autres joueurs. S'il rencontre un crâne, il perd un disque."
        },
        {
            target: "#tutorial-journal",
            title: "Journal, analyse et signalement",
            text: "Suivez chaque coup dans le journal. En cas de comportement suspect, vous pouvez signaler un joueur sans interrompre la partie."
        }
    ];

    const spotlight = document.getElementById("tutorial-spotlight");
    const card = document.getElementById("tutorial-card");
    const counter = document.getElementById("tutorial-counter");
    const title = document.getElementById("tutorial-title");
    const text = document.getElementById("tutorial-text");
    const progress = document.getElementById("tutorial-progress");
    const prev = document.getElementById("tutorial-prev");
    const next = document.getElementById("tutorial-next");
    const close = document.getElementById("tutorial-close");
    const arrow = document.getElementById("tutorial-arrow-line");
    const background = document.getElementById("tutorial-background");

    let currentStep = 0;

    function clamp(value, min, max) {
        return Math.max(min, Math.min(value, max));
    }

    function getTargetBounds(selector) {
        const elements = Array.from(
            document.querySelectorAll(selector)
        );

        if (!elements.length) {
            return null;
        }

        const rects = elements.map(
            el => el.getBoundingClientRect()
        );

        return {
            left: Math.min(...rects.map(r => r.left)),
            top: Math.min(...rects.map(r => r.top)),
            right: Math.max(...rects.map(r => r.right)),
            bottom: Math.max(...rects.map(r => r.bottom))
        };
    }

    function positionTutorialSpotlight() {
        const step = TUTORIAL_STEPS[currentStep];
        const target = getTargetBounds(step.target);

        if (!target) {
            return;
        }

        const vw = window.innerWidth;
        const vh = window.innerHeight;
        const padding = 8;
        const gap = 24;

        const left = clamp(target.left - padding, 4, vw - 8);
        const top = clamp(target.top - padding, 4, vh - 8);
        const right = clamp(target.right + padding, left + 4, vw - 4);
        const bottom = clamp(target.bottom + padding, top + 4, vh - 4);

        const width = right - left;
        const height = bottom - top;

        Object.assign(spotlight.style, {
            left: left + "px",
            top: top + "px",
            width: width + "px",
            height: height + "px"
        });

        const cw = card.offsetWidth;
        const ch = card.offsetHeight;

        const cx = left + width / 2;
        const cy = top + height / 2;

        const candidates = [
            {
                x: cx - cw / 2,
                y: top - ch - gap
            },
            {
                x: cx - cw / 2,
                y: bottom + gap
            },
            {
                x: right + gap,
                y: cy - ch / 2
            },
            {
                x: left - cw - gap,
                y: cy - ch / 2
            }
        ];

        let best = null;
        let bestScore = Infinity;

        for (const candidate of candidates) {
            const x = clamp(candidate.x, 12, vw - cw - 12);
            const y = clamp(candidate.y, 12, vh - ch - 12);

            const overlapX = Math.max(
                0, Math.min(x + cw, right) - Math.max(x, left)
            );

            const overlapY = Math.max(
                0, Math.min(y + ch, bottom) - Math.max(y, top)
            );

            const overlap = overlapX * overlapY;

            const score = overlap * 100
                + Math.abs(candidate.x - x)
                + Math.abs(candidate.y - y);

            if (score < bestScore) {
                bestScore = score;
                best = { x, y };
            }
        }

        card.style.left = best.x + "px";
        card.style.top = best.y + "px";

        const cardX = best.x + cw / 2;
        const cardY = best.y + ch / 2;

        const startX = clamp(cardX, left, right);
        const startY = clamp(cardY, top, bottom);

        const endX = clamp(cx, best.x, best.x + cw);
        const endY = clamp(cy, best.y, best.y + ch);

        arrow.setAttribute("x1", startX);
        arrow.setAttribute("y1", startY);
        arrow.setAttribute("x2", endX);
        arrow.setAttribute("y2", endY);
    }

    function renderStep() {
        const step = TUTORIAL_STEPS[currentStep];

        counter.textContent =
            `Étape ${currentStep + 1} / ${TUTORIAL_STEPS.length}`;

        title.textContent = step.title;
        text.textContent = step.text;

        prev.disabled = currentStep === 0;

        next.textContent =
            currentStep === TUTORIAL_STEPS.length - 1
                ? "Terminer"
                : "Suivant →";

        progress.replaceChildren();

        TUTORIAL_STEPS.forEach((item, index) => {
            const dot = document.createElement("span");
            dot.className = "tutorial-dot";

            if (index === currentStep) {
                dot.classList.add("active");
            }

            progress.appendChild(dot);
        });

        const target = document.querySelector(step.target);

        if (target) {
            target.scrollIntoView({
                block: "nearest",
                inline: "nearest",
                behavior: "instant"
            });
        }

        requestAnimationFrame(positionTutorialSpotlight);
    }

    function stepTutorial(delta) {
        const index = currentStep + delta;

        if (index >= TUTORIAL_STEPS.length) {
            endTutorial();
            return;
        }

        if (index < 0) {
            return;
        }

        currentStep = index;
        renderStep();
    }

    function endTutorial() {
        window.location.assign(close.href);
    }

    prev.addEventListener("click", () => stepTutorial(-1));
    next.addEventListener("click", () => stepTutorial(1));

    window.addEventListener("resize", positionTutorialSpotlight);
    window.addEventListener("scroll", positionTutorialSpotlight);

    document.addEventListener("keydown", event => {
        if (event.key === "Escape") {
            endTutorial();
        }

        if (event.key === "ArrowRight") {
            stepTutorial(1);
        }

        if (event.key === "ArrowLeft") {
            stepTutorial(-1);
        }

        if (event.key === "Tab") {
            const controls = Array.from(
                card.querySelectorAll("a, button:not(:disabled)")
            );

            const first = controls[0];
            const last = controls[controls.length - 1];

            if (event.shiftKey && document.activeElement === first) {
                event.preventDefault();
                last.focus();
            } else if (!event.shiftKey && document.activeElement === last) {
                event.preventDefault();
                first.focus();
            }
        }
    });

    background.inert = true;

    renderStep();
    next.focus({ preventScroll: true });

})();
