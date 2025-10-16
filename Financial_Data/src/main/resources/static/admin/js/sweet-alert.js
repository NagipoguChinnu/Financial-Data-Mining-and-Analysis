// Wait until the DOM is fully loaded
document.addEventListener("DOMContentLoaded", function() {
    // Get the hidden div that Thymeleaf sets
    var messageDiv = document.getElementById("upload-message");

    if (messageDiv) {
        var message = messageDiv.innerText.trim();

        // Only show alert if there is a message
        if (message !== "") {
            Swal.fire({
                title: message,
                icon: message.includes("Successfully") ? "success" : "error",
                confirmButtonText: "OK",
                timer: 3000, // optional: auto-close after 3 seconds
                timerProgressBar: true
            });
        }
    }
});
