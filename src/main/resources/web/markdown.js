/**
 * Lightweight, zero-dependency Markdown renderer in Vanilla JavaScript.
 * Safely renders the user's verbatim ChatGPT SQL study chapters (headings,
 * fenced code blocks with Copy button, GFM tables, lists, blockquotes, bold/italic, inline code).
 */
window.QueryForgeMarkdown = (function () {
    function escapeHtml(str) {
        return String(str)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }

    function renderInline(text) {
        let out = escapeHtml(text);
        // Inline code `...`
        out = out.replace(/`([^`]+)`/g, (_, code) => `<code>${code}</code>`);
        // Bold **...**
        out = out.replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");
        // Italic *...*
        out = out.replace(/(^|[^*])\*([^*\n]+)\*/g, "$1<em>$2</em>");
        return out;
    }

    function isTableSeparator(line) {
        return /^\s*\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)+\|?\s*$/.test(line);
    }

    function parseTableRow(line) {
        let trimmed = line.trim();
        if (trimmed.startsWith("|")) trimmed = trimmed.slice(1);
        if (trimmed.endsWith("|")) trimmed = trimmed.slice(0, -1);
        return trimmed.split("|").map(cell => cell.trim());
    }

    function render(markdown) {
        if (!markdown) return "";
        const lines = markdown.replace(/\r\n/g, "\n").split("\n");
        const html = [];
        let i = 0;

        while (i < lines.length) {
            const line = lines[i];

            // Fenced code blocks ```lang ... ```
            const fenceMatch = line.match(/^```(\w*)/);
            if (fenceMatch) {
                const lang = fenceMatch[1] || "sql";
                const codeLines = [];
                i++;
                while (i < lines.length && !lines[i].startsWith("```")) {
                    codeLines.push(lines[i]);
                    i++;
                }
                i++; // skip closing ```
                const rawCode = codeLines.join("\n");
                const encoded = encodeURIComponent(rawCode);
                html.push(
                    `<pre><button class="code-copy-btn" onclick="copyCodeBlock(this, '${encoded}')">Copy</button>` +
                    `<code class="lang-${escapeHtml(lang)}">${escapeHtml(rawCode)}</code></pre>`
                );
                continue;
            }

            // Blank line
            if (line.trim() === "") {
                i++;
                continue;
            }

            // Horizontal rule
            if (/^(\s*[-*_]\s*){3,}$/.test(line)) {
                html.push("<hr>");
                i++;
                continue;
            }

            // Headings # .. ####
            const headingMatch = line.match(/^(#{1,4})\s+(.*)$/);
            if (headingMatch) {
                const level = headingMatch[1].length;
                html.push(`<h${level}>${renderInline(headingMatch[2])}</h${level}>`);
                i++;
                continue;
            }

            // GFM Table
            if (line.includes("|") && i + 1 < lines.length && isTableSeparator(lines[i + 1])) {
                const headers = parseTableRow(line);
                i += 2; // skip header & separator
                const rows = [];
                while (i < lines.length && lines[i].includes("|") && lines[i].trim() !== "") {
                    rows.push(parseTableRow(lines[i]));
                    i++;
                }
                let tbl = "<table><thead><tr>" +
                    headers.map(h => `<th>${renderInline(h)}</th>`).join("") +
                    "</tr></thead><tbody>";
                for (const r of rows) {
                    tbl += "<tr>" + r.map(c => `<td>${renderInline(c)}</td>`).join("") + "</tr>";
                }
                tbl += "</tbody></table>";
                html.push(tbl);
                continue;
            }

            // Blockquote
            if (line.trim().startsWith(">")) {
                const quoteLines = [];
                while (i < lines.length && lines[i].trim().startsWith(">")) {
                    quoteLines.push(lines[i].trim().replace(/^>\s?/, ""));
                    i++;
                }
                html.push(`<blockquote>${quoteLines.map(renderInline).join("<br>")}</blockquote>`);
                continue;
            }

            // Unordered list
            if (/^\s*[-*•]\s+/.test(line)) {
                const items = [];
                while (i < lines.length && /^\s*[-*•]\s+/.test(lines[i])) {
                    items.push(lines[i].replace(/^\s*[-*•]\s+/, ""));
                    i++;
                }
                html.push("<ul>" + items.map(it => `<li>${renderInline(it)}</li>`).join("") + "</ul>");
                continue;
            }

            // Ordered list
            if (/^\s*\d+\.\s+/.test(line)) {
                const items = [];
                while (i < lines.length && /^\s*\d+\.\s+/.test(lines[i])) {
                    items.push(lines[i].replace(/^\s*\d+\.\s+/, ""));
                    i++;
                }
                html.push("<ol>" + items.map(it => `<li>${renderInline(it)}</li>`).join("") + "</ol>");
                continue;
            }

            // Paragraph
            const paraLines = [];
            while (
                i < lines.length &&
                lines[i].trim() !== "" &&
                !lines[i].startsWith("```") &&
                !/^#{1,4}\s+/.test(lines[i]) &&
                !/^\s*[-*•]\s+/.test(lines[i]) &&
                !/^\s*\d+\.\s+/.test(lines[i]) &&
                !lines[i].trim().startsWith(">") &&
                !(lines[i].includes("|") && i + 1 < lines.length && isTableSeparator(lines[i + 1]))
            ) {
                paraLines.push(lines[i]);
                i++;
            }
            html.push(`<p>${paraLines.map(renderInline).join("<br>")}</p>`);
        }

        return html.join("\n");
    }

    return { render, renderInline, escapeHtml };
})();

function copyCodeBlock(btn, encoded) {
    const text = decodeURIComponent(encoded);
    navigator.clipboard.writeText(text).then(() => {
        const prev = btn.textContent;
        btn.textContent = "Copied!";
        setTimeout(() => { btn.textContent = prev; }, 1200);
    });
}
