
const token = sessionStorage.getItem("CIVICAI_TOKEN");
const role = sessionStorage.getItem("CIVICAI_ROLE");
const email = sessionStorage.getItem("CIVICAI_EMAIL");

const officerEmail = document.getElementById("officerEmail");
const complaintsTable = document.getElementById("complaintsTable");
const complaintMessage = document.getElementById("complaintMessage");

const totalComplaints = document.getElementById("totalComplaints");
const pendingComplaints = document.getElementById("pendingComplaints");
const progressComplaints = document.getElementById("progressComplaints");
const resolvedComplaints = document.getElementById("resolvedComplaints");

const refreshButton = document.getElementById("refreshButton");
const logoutButton = document.getElementById("logoutButton");

const complaintImageUrls = new Set();

if (!token || role !== "OFFICER") {
    window.location.href = "index.html";
}

if (email) {
    officerEmail.textContent = email;
}

// =================================
// LOAD COMPLAINTS
// =================================

async function loadComplaints() {

    refreshButton.disabled = true;
    complaintMessage.textContent = "Loading complaints...";

    try {

        const response = await fetch("/api/complaints/officer", {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        if (response.status === 401 || response.status === 403) {
            throw new Error("Session expired or access denied. Please log in again.");
        }

        if (!response.ok) {
            throw new Error("Unable to load complaints.");
        }

        const complaints = await response.json();

        if (!Array.isArray(complaints)) {
            throw new Error("Unexpected complaint data received.");
        }

        displayComplaints(complaints);

    } catch (error) {

        complaintMessage.textContent = error.message;
        clearComplaintImageUrls();
        complaintsTable.replaceChildren();

    } finally {

        refreshButton.disabled = false;

    }
}

// =================================
// DISPLAY COMPLAINTS
// =================================

function displayComplaints(complaints) {

    clearComplaintImageUrls();
    complaintsTable.replaceChildren();

    let pending = 0;
    let inProgress = 0;
    let resolved = 0;

    complaints.forEach(function (complaint) {

        const status = String(complaint.status || "").toUpperCase();

        if (status === "SUBMITTED" || status === "PENDING") {
            pending++;
        } else if (status === "IN_PROGRESS") {
            inProgress++;
        } else if (status === "RESOLVED") {
            resolved++;
        }

        const row = document.createElement("tr");

        addCell(row, complaint.id);

        // Original citizen complaint photo
        addOfficerComplaintImageCell(row, complaint);

        addCell(row, complaint.category || "N/A");
        addCell(row, complaint.location || "N/A");

        addBadgeCell(
            row,
            formatStatus(status),
            getStatusClass(status)
        );

        const priority = complaint.priorityLevel || "Not assessed";

        addBadgeCell(
            row,
            priority,
            getPriorityClass(priority)
        );

        const actionCell = document.createElement("td");

        if (status !== "RESOLVED" && status !== "REJECTED") {

            const assessButton = document.createElement("button");

            assessButton.type = "button";
            assessButton.textContent = "Assess Priority";
            assessButton.className = "action-button assess-button";

            assessButton.addEventListener("click", function () {
                assessComplaintPriority(complaint, assessButton);
            });

            actionCell.appendChild(assessButton);
        }

        if (status === "SUBMITTED" || status === "PENDING") {

            const startButton = document.createElement("button");

            startButton.type = "button";
            startButton.textContent = "Start Work";
            startButton.className = "action-button start-button";

            actionCell.appendChild(startButton);

            startButton.addEventListener("click", function () {
                updateComplaintStatus(
                    complaint.id,
                    "IN_PROGRESS",
                    startButton
                );
            });

        } else if (status === "IN_PROGRESS") {

            createResolutionUpload(complaint, actionCell);

        } else if (status === "RESOLVED") {

            actionCell.textContent = "Completed";

        } else if (status === "REJECTED") {

            actionCell.textContent = "Closed";

        } else {

            actionCell.textContent = "No action available";
        }

        row.appendChild(actionCell);
        complaintsTable.appendChild(row);

    });

    totalComplaints.textContent = complaints.length;
    pendingComplaints.textContent = pending;
    progressComplaints.textContent = inProgress;
    resolvedComplaints.textContent = resolved;

    complaintMessage.textContent = complaints.length === 0
        ? "No complaints are currently assigned to your department."
        : "Showing " + complaints.length + " complaint(s).";
}

// ========================================
// OFFICER: ORIGINAL COMPLAINT PHOTO
// ========================================

function addOfficerComplaintImageCell(row, complaint) {

    const cell = document.createElement("td");
    cell.className = "complaint-photo-cell";

    if (!complaint.imagePath) {
        cell.textContent = "No photo";
        cell.className += " complaint-photo-empty";
        row.appendChild(cell);
        return;
    }

    cell.textContent = "Loading photo...";
    row.appendChild(cell);

    loadOfficerComplaintImage(complaint.id, cell);
}

async function loadOfficerComplaintImage(complaintId, cell) {

    try {

        const response = await fetch(
            "/api/complaints/" + encodeURIComponent(complaintId) + "/image",
            {
                method: "GET",
                headers: {
                    "Authorization": "Bearer " + token
                }
            }
        );

        if (!response.ok) {
            cell.textContent = "Photo unavailable";
            return;
        }

        const blob = await response.blob();

        if (!blob.type.startsWith("image/")) {
            cell.textContent = "Invalid photo";
            return;
        }

        const imageUrl = URL.createObjectURL(blob);
        complaintImageUrls.add(imageUrl);

        const image = document.createElement("img");

        image.src = imageUrl;
        image.alt = "Original complaint photo";
        image.className = "complaint-photo-thumbnail";
        image.title = "Click to view full photo";

        image.addEventListener("click", function () {
            showOfficerComplaintImage(imageUrl, complaintId);
        });

        cell.replaceChildren(image);

    } catch (error) {

        cell.textContent = "Photo unavailable";
        console.error("Officer complaint photo error:", error);

    }
}

// ========================================
// ENLARGE COMPLAINT PHOTO
// ========================================

function showOfficerComplaintImage(imageUrl, complaintId) {

    let modal = document.getElementById("officerComplaintImageModal");

    if (!modal) {

        modal = document.createElement("div");
        modal.id = "officerComplaintImageModal";
        modal.className = "complaint-image-modal";

        const content = document.createElement("div");
        content.className = "complaint-image-modal-content";

        const closeButton = document.createElement("button");
        closeButton.type = "button";
        closeButton.textContent = "×";
        closeButton.className = "complaint-image-close";

        const heading = document.createElement("h3");
        heading.id = "officerComplaintImageHeading";

        const fullImage = document.createElement("img");
        fullImage.id = "officerComplaintFullImage";
        fullImage.alt = "Full complaint photo";

        closeButton.addEventListener("click", function () {
            modal.hidden = true;
        });

        modal.addEventListener("click", function (event) {
            if (event.target === modal) {
                modal.hidden = true;
            }
        });

        content.appendChild(closeButton);
        content.appendChild(heading);
        content.appendChild(fullImage);

        modal.appendChild(content);
        document.body.appendChild(modal);
    }

    document.getElementById("officerComplaintImageHeading").textContent =
        "Problem Photo — Complaint #" + complaintId;

    document.getElementById("officerComplaintFullImage").src = imageUrl;

    modal.hidden = false;
}

function clearComplaintImageUrls() {

    complaintImageUrls.forEach(function (url) {
        URL.revokeObjectURL(url);
    });

    complaintImageUrls.clear();

    const modal = document.getElementById("officerComplaintImageModal");

    if (modal) {
        modal.hidden = true;
    }
}

// =================================
// CREATE RESOLUTION PHOTO UPLOAD
// =================================

function createResolutionUpload(complaint, container) {

    const uploadPanel = document.createElement("div");
    uploadPanel.className = "resolution-upload-panel";

    const heading = document.createElement("p");
    heading.textContent = "Upload Resolution Photo";
    heading.className = "proof-message";

    const fileInput = document.createElement("input");
    fileInput.type = "file";
    fileInput.accept = "image/jpeg,image/png,image/webp";
    fileInput.className = "resolution-file-input";

    const preview = document.createElement("img");
    preview.className = "resolution-preview";
    preview.alt = "Resolution photo preview";
    preview.style.display = "none";
    preview.style.maxWidth = "150px";
    preview.style.maxHeight = "110px";
    preview.style.marginTop = "10px";
    preview.style.borderRadius = "8px";

    const uploadButton = document.createElement("button");
    uploadButton.type = "button";
    uploadButton.textContent = "Upload & Resolve";
    uploadButton.className = "action-button start-button";
    uploadButton.disabled = true;

    const message = document.createElement("p");
    message.className = "resolution-upload-message";

    let selectedFile = null;
    let previewUrl = null;

    fileInput.addEventListener("change", function () {

        selectedFile = fileInput.files[0] || null;

        if (previewUrl) {
            URL.revokeObjectURL(previewUrl);
            previewUrl = null;
        }

        preview.style.display = "none";
        uploadButton.disabled = true;
        message.textContent = "";

        if (!selectedFile) {
            return;
        }

        const allowedTypes = [
            "image/jpeg",
            "image/png",
            "image/webp"
        ];

        if (!allowedTypes.includes(selectedFile.type)) {
            message.textContent = "Please select a JPG, PNG or WEBP image.";
            selectedFile = null;
            fileInput.value = "";
            return;
        }

        if (selectedFile.size > 5 * 1024 * 1024) {
            message.textContent = "Image size must not exceed 5 MB.";
            selectedFile = null;
            fileInput.value = "";
            return;
        }

        previewUrl = URL.createObjectURL(selectedFile);
        preview.src = previewUrl;
        preview.style.display = "block";

        uploadButton.disabled = false;
        message.textContent = "Photo selected successfully.";
    });

    uploadButton.addEventListener("click", function () {

        if (!selectedFile) {
            message.textContent = "Please select a resolution photo first.";
            return;
        }

        uploadResolutionPhoto(
            complaint.id,
            selectedFile,
            uploadButton,
            fileInput,
            message
        );
    });

    uploadPanel.appendChild(heading);
    uploadPanel.appendChild(fileInput);
    uploadPanel.appendChild(preview);
    uploadPanel.appendChild(message);
    uploadPanel.appendChild(uploadButton);

    container.appendChild(uploadPanel);
}

// =================================
// UPLOAD RESOLUTION PHOTO
// =================================

async function uploadResolutionPhoto(
    complaintId,
    imageFile,
    button,
    fileInput,
    message
) {

    const formData = new FormData();

    formData.append("image", imageFile);

    button.disabled = true;
    fileInput.disabled = true;
    button.textContent = "Uploading...";
    message.textContent = "Uploading resolution photo...";

    try {

        const response = await fetch(
            "/api/complaints/officer/" + complaintId + "/resolve",
            {
                method: "POST",
                headers: {
                    "Authorization": "Bearer " + token
                },
                body: formData
            }
        );

        const responseText = await response.text();

        if (response.status === 401 || response.status === 403) {
            throw new Error("You are not authorized to resolve this complaint.");
        }

        if (!response.ok) {
            throw new Error(
                responseText || "Unable to upload resolution photo."
            );
        }

        message.textContent = "Complaint resolved successfully!";

        window.alert(
            "Resolution photo uploaded and complaint resolved successfully!"
        );

        await loadComplaints();

    } catch (error) {

        message.textContent = error.message;
        button.disabled = false;
        fileInput.disabled = false;
        button.textContent = "Upload & Resolve";

    }
}

// =================================
// ADD TABLE CELL
// =================================

function addCell(row, value) {

    const cell = document.createElement("td");
    cell.textContent = value ?? "N/A";

    row.appendChild(cell);
}

// =================================
// ADD STATUS BADGE
// =================================

function addBadgeCell(row, value, className) {

    const cell = document.createElement("td");
    const badge = document.createElement("span");

    badge.textContent = value;
    badge.className = className;

    cell.appendChild(badge);
    row.appendChild(cell);
}

// =================================
// STATUS STYLING
// =================================

function getStatusClass(status) {

    if (status === "SUBMITTED" || status === "PENDING") {
        return "status-badge status-pending";
    }

    if (status === "IN_PROGRESS") {
        return "status-badge status-progress";
    }

    if (status === "RESOLVED") {
        return "status-badge status-resolved";
    }

    if (status === "REJECTED") {
        return "status-badge status-rejected";
    }

    return "status-badge status-default";
}

// =================================
// PRIORITY STYLING
// =================================

function getPriorityClass(priority) {

    const value = String(priority).toUpperCase();

    if (value.includes("CRITICAL") || value.includes("VERY HIGH")) {
        return "priority-badge priority-critical";
    }

    if (value.includes("HIGH")) {
        return "priority-badge priority-high";
    }

    if (value.includes("MEDIUM")) {
        return "priority-badge priority-medium";
    }

    if (value.includes("LOW")) {
        return "priority-badge priority-low";
    }

    return "priority-badge priority-default";
}

// =================================
// FORMAT STATUS
// =================================

function formatStatus(status) {

    if (status === "SUBMITTED") return "Pending";
    if (status === "PENDING") return "Pending";
    if (status === "IN_PROGRESS") return "In Progress";
    if (status === "RESOLVED") return "Resolved";

    return status || "Unknown";
}

// =================================
// ASSESS COMPLAINT PRIORITY
// =================================

async function assessComplaintPriority(complaint, button) {

    const severityInput = window.prompt(
        "Enter severity score for complaint #" + complaint.id + " (1 to 5):",
        complaint.severityScore || "3"
    );

    if (severityInput === null) return;

    const severityScore = Number(severityInput);

    if (!Number.isInteger(severityScore) ||
        severityScore < 1 || severityScore > 5) {

        window.alert("Severity score must be a whole number between 1 and 5.");
        return;
    }

    const areaInput = window.prompt(
        "Enter affected area percentage (0 to 100):",
        complaint.affectedAreaPercentage ?? "50"
    );

    if (areaInput === null) return;

    const affectedAreaPercentage = Number(areaInput);

    if (!Number.isFinite(affectedAreaPercentage) ||
        affectedAreaPercentage < 0 || affectedAreaPercentage > 100) {

        window.alert("Affected area must be between 0 and 100.");
        return;
    }

    button.disabled = true;
    button.textContent = "Assessing...";

    try {

        const response = await fetch(
            "/api/complaints/officer/" + complaint.id + "/priority-assessment",
            {
                method: "PUT",
                headers: {
                    "Content-Type": "application/json",
                    "Authorization": "Bearer " + token
                },
                body: JSON.stringify({
                    severityScore: severityScore,
                    affectedAreaPercentage: affectedAreaPercentage
                })
            }
        );

        if (response.status === 401 || response.status === 403) {
            throw new Error("You are not authorized to assess this complaint.");
        }

        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(errorText || "Unable to assess complaint priority.");
        }

        window.alert("Priority assessment saved successfully!");

        await loadComplaints();

    } catch (error) {

        window.alert(error.message);
        button.disabled = false;
        button.textContent = "Assess Priority";

    }
}

// =================================
// UPDATE COMPLAINT STATUS
// =================================

async function updateComplaintStatus(complaintId, newStatus, button) {

    const confirmed = window.confirm(
        "Are you sure you want to start working on complaint #" + complaintId + "?"
    );

    if (!confirmed) return;

    button.disabled = true;
    button.textContent = "Updating...";

    try {

        const response = await fetch(
            "/api/complaints/officer/" + complaintId + "/status",
            {
                method: "PUT",
                headers: {
                    "Content-Type": "application/json",
                    "Authorization": "Bearer " + token
                },
                body: JSON.stringify({
                    status: newStatus
                })
            }
        );

        if (response.status === 401 || response.status === 403) {
            throw new Error("You are not authorized to update this complaint.");
        }

        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(errorText || "Unable to update complaint status.");
        }

        window.alert("Complaint status updated successfully!");

        await loadComplaints();

    } catch (error) {

        window.alert(error.message);
        button.disabled = false;
        button.textContent = "Start Work";

    }
}

// =================================
// REFRESH BUTTON
// =================================

refreshButton.addEventListener("click", function () {
    loadComplaints();
});

// =================================
// LOGOUT
// =================================

logoutButton.addEventListener("click", function () {

    clearComplaintImageUrls();

    sessionStorage.removeItem("CIVICAI_TOKEN");
    sessionStorage.removeItem("CIVICAI_ROLE");
    sessionStorage.removeItem("CIVICAI_EMAIL");

    window.location.href = "index.html";
});

// =================================
// INITIAL LOAD
// =================================

if (token && role === "OFFICER") {
    loadComplaints();
}
