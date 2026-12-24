
const loginForm = document.getElementById("loginForm");
const loginButton = document.getElementById("loginButton");
const message = document.getElementById("message");

loginForm.addEventListener("submit", async function (event) {

    event.preventDefault();

    const email = document.getElementById("email").value.trim();
    const password = document.getElementById("password").value;

    loginButton.disabled = true;
    loginButton.textContent = "Signing in...";
    message.textContent = "";
    message.style.color = "#d93025";

    try {

        const response = await fetch("/api/users/login", {
            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify({
                email: email,
                password: password
            })
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(data.message || "Login failed.");
        }

        const role = String(data.role || "").toUpperCase();

        if (role !== "OFFICER" && role !== "ADMIN") {
            message.textContent =
                "This portal is only for officers and administrators.";
            return;
        }

        if (!data.token) {
            throw new Error("Authentication token was not received.");
        }

        sessionStorage.setItem("CIVICAI_TOKEN", data.token);
        sessionStorage.setItem("CIVICAI_ROLE", role);
        sessionStorage.setItem("CIVICAI_EMAIL", email);

        message.style.color = "#078f89";
        message.textContent = "Login successful! Redirecting...";

        if (role === "OFFICER") {
            window.location.href = "officer.html";
        } else {
            window.location.href = "admin.html";
        }

    } catch (error) {

        message.style.color = "#d93025";
        message.textContent =
            error.message || "Unable to connect to the server.";

    } finally {

        loginButton.disabled = false;
        loginButton.textContent = "Sign In";

    }

});
