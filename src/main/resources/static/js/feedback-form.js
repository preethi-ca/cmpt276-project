const feedbackForm = document.getElementById("feedbackForm");

if (feedbackForm) {
    const sendButton = feedbackForm.querySelector('button[type="submit"]');

    feedbackForm.addEventListener("submit", function () {
        sendButton.disabled = true;
    });

    //the back button can bring the page back with the button still disabled
    window.addEventListener("pageshow", function () {
        sendButton.disabled = false;
    });
}
