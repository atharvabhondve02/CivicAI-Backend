
const token = sessionStorage.getItem("CIVICAI_TOKEN");
const role = sessionStorage.getItem("CIVICAI_ROLE");
const email = sessionStorage.getItem("CIVICAI_EMAIL");

const adminEmail = document.getElementById("adminEmail");
const logoutButton = document.getElementById("logoutButton");
const refreshButton = document.getElementById("refreshButton");

const complaintsTable = document.getElementById("complaintsTable");
const departmentsTable = document.getElementById("departmentsTable");
const officersTable = document.getElementById("officersTable");
const complaintMessage = document.getElementById("complaintMessage");

const complaintImageUrls = new Set();

if (!token || role !== "ADMIN") {
    window.location.href = "index.html";
}

if (email && adminEmail) {
    adminEmail.textContent = email;
}

async function fetchAdminData(endpoint) {
    const response = await fetch(endpoint, {
        method: "GET",
        headers: {
            "Authorization": "Bearer " + token
        }
    });

    if (response.status === 401 || response.status === 403) {
        throw new Error(
            "Your session is invalid or access is denied. Please log in again."
        );
    }

    if (!response.ok) {
        throw new Error("Unable to load " + endpoint);
    }

    return await response.json();
}

async function loadDashboard() {
    refreshButton.disabled = true;
    complaintMessage.textContent = "Loading dashboard data...";

    try {
        const results = await Promise.all([
            fetchAdminData("/api/admin/dashboard/stats"),
            fetchAdminData("/api/admin/departments"),
            fetchAdminData("/api/admin/officers"),
            fetchAdminData("/api/admin/complaints")
        ]);

        displayStatistics(results[0]);
        displayDepartments(results[1]);
        displayOfficers(results[2]);
        displayComplaints(results[3]);

    } catch (error) {
        complaintMessage.textContent = error.message;

    } finally {
        refreshButton.disabled = false;
    }
}

function displayStatistics(stats) {
    document.getElementById("totalCitizens").textContent =
        stats.totalCitizens ?? 0;

    document.getElementById("totalOfficers").textContent =
        stats.totalOfficers ?? 0;

    document.getElementById("totalComplaints").textContent =
        stats.totalComplaints ?? 0;

    document.getElementById("totalCitizenReports").textContent =
        stats.totalCitizenReports ?? 0;

    document.getElementById("pendingComplaints").textContent =
        stats.pendingComplaints ?? 0;

    document.getElementById("inProgressComplaints").textContent =
        stats.inProgressComplaints ?? 0;

    document.getElementById("resolvedComplaints").textContent =
        stats.resolvedComplaints ?? 0;

    document.getElementById("escalatedComplaints").textContent =
        stats.escalatedComplaints ?? 0;

    document.getElementById("warningComplaints").textContent =
        stats.warningComplaints ?? 0;

    document.getElementById("overdueComplaints").textContent =
        stats.overdueComplaints ?? 0;

    document.getElementById("criticalComplaints").textContent =
        stats.criticalComplaints ?? 0;
}

function displayDepartments(departments) {
    departmentsTable.replaceChildren();

    Object.entries(departments).forEach(function (entry) {
        const row = document.createElement("tr");

        addCell(row, entry[0]);
        addCell(row, entry[1]);

        departmentsTable.appendChild(row);
    });
}

function displayOfficers(officers) {
    officersTable.replaceChildren();

    officers.forEach(function (officer) {
        const row = document.createElement("tr");

        addCell(row, officer.id);
        addCell(row, officer.name || "N/A");
        addCell(row, officer.email || "N/A");

        const roleCell = document.createElement("td");
        const roleBadge = document.createElement("span");

        roleBadge.className = "admin-role-badge";
        roleBadge.textContent = officer.role || "N/A";

        roleCell.appendChild(roleBadge);
        row.appendChild(roleCell);

        officersTable.appendChild(row);
    });

    if (officers.length === 0) {
        const row = document.createElement("tr");
        addCell(row, "No officers registered.");
        officersTable.appendChild(row);
    }
}

function displayComplaints(complaints) {
    clearComplaintImageUrls();
    complaintsTable.replaceChildren();

    complaints.forEach(function (complaint) {
        const row = document.createElement("tr");

        addCell(row, complaint.id);

        // Original citizen-reported problem photo
        addComplaintImageCell(row, complaint);

        addCell(row, complaint.category || "N/A");
        addCell(row, complaint.department || "N/A");

        addBadgeCell(
            row,
            formatStatus(complaint.status),
            getStatusClass(complaint.status)
        );

        addBadgeCell(
            row,
            complaint.priorityLevel || "Not assessed",
            getPriorityClass(complaint.priorityLevel)
        );

        addCell(row, complaint.reportCount ?? 0);

        complaintsTable.appendChild(row);
    });

    if (complaints.length === 0) {
        complaintMessage.textContent = "No complaints found.";
    } else {
        complaintMessage.textContent =
            "Showing " + complaints.length + " main complaint(s).";
    }
}

function addComplaintImageCell(row, complaint) {
    const cell = document.createElement("td");

    if (!complaint.imagePath) {
        cell.textContent = "No photo";
        cell.className = "complaint-photo-empty";
        row.appendChild(cell);
        return;
    }

    cell.textContent = "Loading photo...";
    cell.className = "complaint-photo-cell";

    row.appendChild(cell);

    loadComplaintImage(complaint.id, cell);
}

async function loadComplaintImage(complaintId, cell) {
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
        image.alt = "Problem reported in complaint " + complaintId;
        image.className = "complaint-photo-thumbnail";
        image.title = "Click to view full photo";

        image.addEventListener("click", function () {
            showComplaintImage(imageUrl, complaintId);
        });

        cell.replaceChildren(image);

    } catch (error) {
        cell.textContent = "Photo unavailable";
        console.error("Complaint image error:", error);
    }
}

function showComplaintImage(imageUrl, complaintId) {
    let modal = document.getElementById("complaintImageModal");

    if (!modal) {
        modal = document.createElement("div");
        modal.id = "complaintImageModal";
        modal.className = "complaint-image-modal";

        const content = document.createElement("div");
        content.className = "complaint-image-modal-content";

        const closeButton = document.createElement("button");
        closeButton.type = "button";
        closeButton.textContent = "×";
        closeButton.className = "complaint-image-close";

        const heading = document.createElement("h3");
        heading.id = "complaintImageHeading";

        const fullImage = document.createElement("img");
        fullImage.id = "complaintFullImage";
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

    document.getElementById("complaintImageHeading").textContent =
        "Problem Photo — Complaint #" + complaintId;

    document.getElementById("complaintFullImage").src = imageUrl;

    modal.hidden = false;
}

function clearComplaintImageUrls() {
    complaintImageUrls.forEach(function (url) {
        URL.revokeObjectURL(url);
    });

    complaintImageUrls.clear();

    const modal = document.getElementById("complaintImageModal");

    if (modal) {
        modal.hidden = true;
    }
}

function addCell(row, value) {
    const cell = document.createElement("td");
    cell.textContent = value ?? "N/A";

    row.appendChild(cell);
}

function addBadgeCell(row, value, className) {
    const cell = document.createElement("td");
    const badge = document.createElement("span");

    badge.textContent = value;
    badge.className = className;

    cell.appendChild(badge);
    row.appendChild(cell);
}

function getStatusClass(status) {
    const value = String(status || "").toUpperCase();

    if (value === "SUBMITTED" || value === "PENDING") {
        return "status-badge status-pending";
    }

    if (value === "IN_PROGRESS") {
        return "status-badge status-progress";
    }

    if (value === "RESOLVED") {
        return "status-badge status-resolved";
    }

    if (value === "REJECTED") {
        return "status-badge status-rejected";
    }

    return "status-badge status-default";
}

function getPriorityClass(priority) {
    const value = String(priority || "").toUpperCase();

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

function formatStatus(status) {
    const value = String(status || "").toUpperCase();

    if (value === "SUBMITTED" || value === "PENDING") {
        return "Pending";
    }

    if (value === "IN_PROGRESS") {
        return "In Progress";
    }

    if (value === "RESOLVED") {
        return "Resolved";
    }

    return value || "Unknown";
}

refreshButton.addEventListener("click", function () {
    loadDashboard();
});

logoutButton.addEventListener("click", function () {
    sessionStorage.removeItem("CIVICAI_TOKEN");
    sessionStorage.removeItem("CIVICAI_ROLE");
    sessionStorage.removeItem("CIVICAI_EMAIL");

    window.location.href = "index.html";
});

if (token && role === "ADMIN") {
    loadDashboard();
}

// =================================
// ADD OFFICER FUNCTIONALITY
// =================================

const addOfficerButton = document.getElementById("addOfficerButton");
const addOfficerPanel = document.getElementById("addOfficerPanel");
const closeOfficerForm = document.getElementById("closeOfficerForm");
const addOfficerForm = document.getElementById("addOfficerForm");
const createOfficerButton = document.getElementById("createOfficerButton");
const officerFormMessage = document.getElementById("officerFormMessage");

addOfficerButton.addEventListener("click", function () {
    addOfficerPanel.hidden = false;
    officerFormMessage.textContent = "";
    document.getElementById("officerName").focus();
});

closeOfficerForm.addEventListener("click", function () {
    addOfficerPanel.hidden = true;
    addOfficerForm.reset();
    officerFormMessage.textContent = "";
});

addOfficerForm.addEventListener("submit", async function (event) {
    event.preventDefault();

    const officerData = {
        name: document.getElementById("officerName").value.trim(),
        email: document.getElementById("officerEmailInput").value.trim(),
        password: document.getElementById("officerPassword").value,
        phone: document.getElementById("officerPhone").value.trim(),
        department: document.getElementById("officerDepartment").value
    };

    createOfficerButton.disabled = true;
    createOfficerButton.textContent = "Creating Account...";

    officerFormMessage.style.color = "#667085";
    officerFormMessage.textContent = "Registering officer...";

    try {
        const response = await fetch("/api/users/admin/create-officer", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Authorization": "Bearer " + token
            },
            body: JSON.stringify(officerData)
        });

        const responseText = await response.text();

        let result = {};

        try {
            result = responseText ? JSON.parse(responseText) : {};
        } catch (error) {
            result = { message: responseText };
        }

        if (!response.ok) {
            throw new Error(
                result.message || "Unable to create officer account."
            );
        }

        officerFormMessage.style.color = "#078f89";
        officerFormMessage.textContent =
            result.message || "Officer account created successfully!";

        addOfficerForm.reset();

        await loadDashboard();

    } catch (error) {
        officerFormMessage.style.color = "#d93025";
        officerFormMessage.textContent =
            error.message || "Unable to connect to the server.";

    } finally {
        createOfficerButton.disabled = false;
        createOfficerButton.textContent = "Create Officer Account";
    }
});
