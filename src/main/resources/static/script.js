const API_BASE = "/api/files";

/* ==========================
   1. UPLOAD FILE
========================== */
async function uploadFile() {
    const fileInput = document.getElementById("fileInput");
    if (!fileInput.files.length) return alert("Select a CSV file");

    const form = new FormData();
    form.append("file", fileInput.files[0]);
    form.append("uploadedBy", "web-user"); 

    const res = await fetch(API_BASE + "/upload", {
        method: "POST",
        body: form,
    });

    const data = await res.json();
    if (!data) return alert("Upload failed");

    const id = data.id || data.data?.id;

    document.getElementById("uploadResult").innerHTML =
        `<div class="alert">Uploaded Successfully.<br>File ID: <b>${id}</b></div>`;

    if (id) {
        document.getElementById("validateFileId").value = id;
        document.getElementById("rowsFileId").value = id;
        document.getElementById("exportFileId").value = id;
        document.getElementById("deleteFileId").value = id;
    }
}

/* ==========================
   2. VALIDATE FILE
========================== */
async function validateFile() {
    const id = document.getElementById("validateFileId").value.trim();
    if (!id) return alert("Paste a File UUID");

    try {
        const res = await fetch(`${API_BASE}/${id}/validate`, { method: "POST" });
        const json = await res.json();

        if (!json || json.status !== "success") {
            document.getElementById("validateResult").innerHTML =
                `<div class="alert error">Validation failed: ${json?.message}</div>`;
            return;
        }

        const d = json.data;

        let html = `
            <div class="card">
                <h3>Validation Result</h3>
                <p><b>Total Rows:</b> ${d.totalRows}</p>
                <p><b>Duplicate Count:</b> ${d.duplicateCount}</p>
                <p><b>Missing Fields Rows:</b> ${d.missingFieldsCount}</p>
        `;

        if (d.duplicates?.length) {
            html += "<h4>Duplicates</h4><ul>";
            d.duplicates.forEach(x => {
                html += `<li>Row ${x.rowNumber} (duplicate of ${x.duplicateOfRow})</li>`;
            });
            html += "</ul>";
        }

        if (d.missingFieldsRows?.length) {
            html += "<h4>Missing Fields</h4><ul>";
            d.missingFieldsRows.forEach(x => {
                html += `<li>Row ${x.rowNumber}: ${x.fields.join(", ")}</li>`;
            });
            html += "</ul>";
        }

        html += "</div>";

        document.getElementById("validateResult").innerHTML = html;

    } catch (err) {
        console.error(err);
        document.getElementById("validateResult").innerHTML =
            `<div class="alert error">Validation failed! Check console.</div>`;
    }
}

/* ==========================
   3. FETCH ROWS
========================== */
async function fetchRows() {
    const id = document.getElementById("rowsFileId").value.trim();
    if (!id) return alert("Paste a File UUID");

    try {
        const res = await fetch(`${API_BASE}/${id}/rows`);
        const json = await res.json();

        if (!json || json.status !== "success") {
            document.getElementById("rowsResult").innerText = "Fetch rows failed";
            return;
        }

        const data = json.data;
        const correctRows = data.correctRows || [];
        const duplicateRows = data.duplicateRows || [];

        let html = "";

        html += `<div class="card"><h3>Correct Rows</h3>`;
        html += correctRows.length ? buildTable(correctRows) : "<div>No correct rows</div>";
        html += "</div>";

        html += `<div class="card"><h3>Duplicate Rows</h3>`;
        html += duplicateRows.length ? buildTable(duplicateRows) : "<div>No duplicate rows</div>";
        html += "</div>";

        document.getElementById("rowsResult").innerHTML = html;

    } catch (err) {
        console.error(err);
        document.getElementById("rowsResult").innerText = "Fetch rows failed";
    }
}

function buildTable(rows) {
    if (!rows.length) return "<div>No data</div>";

    let html = `<table class="table"><thead><tr>`;
    const headers = Object.keys(rows[0]);

    headers.forEach(h => html += `<th>${h}</th>`);
    html += `</tr></thead><tbody>`;

    rows.forEach(row => {
        html += "<tr>";
        headers.forEach(h => html += `<td>${row[h] ?? ""}</td>`);
        html += "</tr>";
    });

    html += "</tbody></table>";
    return html;
}

/* ==========================
   4. EXPORT CSV
========================== */
async function exportCsv() {
    const id = document.getElementById("exportFileId").value.trim();
    if (!id) return alert("Paste File UUID");
    window.location.href = `${API_BASE}/export/${id}`;
}

/* ==========================
   5. DELETE FILE
========================== */
async function deleteFile() {
    const id = document.getElementById("deleteFileId").value.trim();
    if (!id) return alert("Paste File UUID");

    const res = await fetch(`${API_BASE}/${id}`, { method: "DELETE" });
    const json = await res.json();

    if (!json || json.status !== "success") {
        document.getElementById("deleteResult").innerHTML =
            `<div class="alert error">Delete failed: ${json?.message}</div>`;
        return;
    }

    document.getElementById("deleteResult").innerHTML =
        `<div class="alert success">File deleted successfully</div>`;
}
