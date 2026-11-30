<%@ page contentType="text/html;charset=UTF-8" language="java" isELIgnored="true" %>
<%@ page import="com.Travel.util.HtmlEscapeUtil" %>
<%
    String loggedUser = (String) session.getAttribute("loggedUser");
    if (loggedUser == null) {
        response.sendRedirect("login.jsp");
        return;
    }
    String bookingSuccess = (String) request.getAttribute("bookingSuccess");
    String bookingError = (String) request.getAttribute("bookingError");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Dashboard - TravelPlatform</title>
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <link rel="stylesheet" href="css/style.css">
    <script>
        (function () {
            if (localStorage.getItem('travelPlatformTheme') === 'dark') {
                document.documentElement.setAttribute('data-theme', 'dark');
            }
        })();
    </script>
</head>
<body>

    <div class="navbar navbar-overlay">
        <h2 class="brand-title"><i class="fa-solid fa-plane-departure"></i> TravelPlatform</h2>
        <div class="nav-links">
            <span class="nav-user"><i class="fa-solid fa-user"></i> <%= HtmlEscapeUtil.escapeHtml(loggedUser) %></span>
            <a onclick="openHistoryModal()"><i class="fa-solid fa-clock-rotate-left"></i> My Trips &amp; Transactions</a>
            <a href="mailto:shivamparashar912@gmail.com"><i class="fa-solid fa-headset"></i> Support</a>
            <button type="button" id="themeToggleBtn" class="theme-toggle-btn" onclick="toggleTheme()" aria-label="Toggle dark mode">
                <i class="fa-solid fa-moon"></i> <span>Dark</span>
            </button>
            <a href="LogoutServlet" class="logout-link">Log Out</a>
        </div>
    </div>
    <div class="hero"></div>

    <div class="search-widget">
        <div class="widget-nav">
            <div class="widget-nav-item active" onclick="switchTab('Flight', 'FROM', 'TO', this)"><i class="fa-solid fa-plane"></i><span>Flights</span></div>
            <div class="widget-nav-item" onclick="switchTab('Hotel', 'CITY', 'HOTEL NAME', this)"><i class="fa-solid fa-hotel"></i><span>Hotels</span></div>
            <div class="widget-nav-item" onclick="switchTab('Homestay', 'CITY', 'PROPERTY', this)"><i class="fa-solid fa-house"></i><span>Homestays</span></div>
            <div class="widget-nav-item" onclick="switchTab('Train', 'STATION FROM', 'STATION TO', this)"><i class="fa-solid fa-train"></i><span>Trains</span></div>
            <div class="widget-nav-item" onclick="switchTab('Bus', 'BOARDING', 'DROP-OFF', this)"><i class="fa-solid fa-bus"></i><span>Buses</span></div>
            <div class="widget-nav-item" onclick="switchTab('Cab', 'PICKUP LOCATION', 'DROP LOCATION', this)"><i class="fa-solid fa-taxi"></i><span>Cabs</span></div>
        </div>

        <div id="searchErrorMsg" class="alert-error"></div>

        <form action="SearchServlet" method="post" id="main-search-form" novalidate>
            <input type="hidden" name="serviceType" id="serviceType" value="Flight">
            <div class="search-inputs">
                <div class="input-box"><label id="lbl-origin" for="originInput">FROM</label><input id="originInput" type="text" name="origin" value="New Delhi"></div>
                <div class="input-box"><label id="lbl-dest" for="destinationInput">TO</label><input id="destinationInput" type="text" name="destination" value="Goa" required></div>
                <div class="input-box"><label for="durationInput">NO. OF DAYS</label><input id="durationInput" type="number" name="duration" value="5" min="1" max="30" required></div>
                <div class="input-box">
                    <label for="classType">CLASS / TYPE</label>
                    <select name="travelClass" id="classType" class="form-control">
                        <option value="Economy">Economy</option>
                        <option value="Business">Business</option>
                        <option value="First Class">First Class</option>
                    </select>
                </div>
            </div>
            <button type="submit" id="searchBtn" class="search-btn">SEARCH</button>
        </form>
    </div>

    <h3 class="section-heading">Top Destinations (Dynamic AI Itinerary Included)</h3>
    <% if (bookingSuccess != null || bookingError != null) { %>
    <div class="banner-container">
        <% if (bookingSuccess != null) { %>
        <div class="alert-success"><%= HtmlEscapeUtil.escapeHtml(bookingSuccess) %></div>
        <% } %>
        <% if (bookingError != null) { %>
        <div class="alert-error is-visible"><%= HtmlEscapeUtil.escapeHtml(bookingError) %></div>
        <% } %>
    </div>
    <% } %>

    <div class="grid" id="destGrid">
        <!-- Dynamically injected via JavaScript below -->
    </div>

    <div id="historyModal" class="modal">
        <div class="modal-content">
            <h2 class="modal-title">Your Travel &amp; Transaction History</h2>
            <div id="historyContent" class="history-list">
                <div class="loading-state"><i class="fa-solid fa-spinner fa-spin"></i> Loading your trips and transactions...</div>
            </div>
            <div class="modal-actions">
                <a href="HistoryServlet?export=csv" class="modal-download-btn"><i class="fa-solid fa-download"></i> Download CSV</a>
                <button class="modal-close-btn" onclick="document.getElementById('historyModal').style.display='none'">Close</button>
            </div>
        </div>
    </div>

    <div class="ai-chatbot">
        <button class="ai-btn" aria-label="Open AI Travel Assistant" onclick="toggleChatWindow()"><i class="fa-solid fa-robot"></i></button>
        <div class="chat-window" id="chatWindow">
            <div class="chat-header">
                <span>Gemini AI Agent</span>
                <span class="chat-close" onclick="document.getElementById('chatWindow').style.display='none'">✖</span>
            </div>
            <div class="chat-body" id="chatBody"><div class="bot-msg">Hi! I am live. Ask me to plan a trip or suggest destinations!</div></div>
            <div class="chat-footer">
                <input type="text" id="chatInput" placeholder="Type a message...">
                <button id="chatSendBtn" onclick="askGemini()">SEND</button>
            </div>
        </div>
    </div>

    <script>
        function updateThemeButton() {
            const btn = document.getElementById('themeToggleBtn');
            if (!btn) return;
            const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
            btn.innerHTML = isDark
                ? '<i class="fa-solid fa-sun"></i> <span>Light</span>'
                : '<i class="fa-solid fa-moon"></i> <span>Dark</span>';
        }

        function toggleTheme() {
            const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
            const nextTheme = isDark ? 'light' : 'dark';
            if (nextTheme === 'dark') {
                document.documentElement.setAttribute('data-theme', 'dark');
            } else {
                document.documentElement.removeAttribute('data-theme');
            }
            localStorage.setItem('travelPlatformTheme', nextTheme);
            updateThemeButton();
        }
        updateThemeButton();

        function escapeHtml(str) {
            return String(str)
                .replace(/&/g, "&amp;")
                .replace(/</g, "&lt;")
                .replace(/>/g, "&gt;")
                .replace(/"/g, "&quot;")
                .replace(/'/g, "&#39;");
        }

        function formatAiText(text) {
            return escapeHtml(text)
                .replace(/\*\*(.*?)\*\*/g, '<b>$1</b>')
                .replace(/\n/g, '<br>');
        }

        const destinations = [
            { name: "Goa", img: "https://images.unsplash.com/photo-1512343879784-a960bf40e7f2?w=400&q=80" },
            { name: "Maldives", img: "https://images.unsplash.com/photo-1514282401047-d79a71a590e8?w=400&q=80" },
            { name: "Dubai", img: "https://images.unsplash.com/photo-1512453979798-5ea266f8880c?w=400&q=80" },
            { name: "Bali", img: "https://images.unsplash.com/photo-1537996194471-e657df975ab4?w=400&q=80" },
            { name: "Paris", img: "https://images.unsplash.com/photo-1499856871958-5b9627545d1a?w=400&q=80" },
            { name: "Tokyo", img: "https://images.unsplash.com/photo-1540959733332-eab4deabeeaf?w=400&q=80" },
            { name: "Swiss Alps", img: "https://images.unsplash.com/photo-1530122037265-a5f1f91d3b99?w=400&q=80" },
            { name: "Kerala", img: "https://images.unsplash.com/photo-1602216056096-3b40cc0c9944?w=400&q=80" },
            { name: "Singapore", img: "https://images.unsplash.com/photo-1525625293386-3f8f99389edd?w=400&q=80" },
            { name: "London", img: "https://images.unsplash.com/photo-1513635269975-59693e0cd102?w=400&q=80" }
        ];

        const grid = document.getElementById("destGrid");
        let cardsHtml = "";
        destinations.forEach(function (dest, index) {
            const safeName = escapeHtml(dest.name);
            const encodedName = encodeURIComponent(dest.name);
            cardsHtml +=
                '<div class="card">' +
                    '<img src="' + dest.img + '" alt="' + safeName + '">' +
                    '<div class="card-details">' +
                        '<div class="card-title">' + safeName + '</div>' +
                        '<select id="srv-' + index + '" class="card-select">' +
                            '<option value="Flight">✈️ Flights</option>' +
                            '<option value="Hotel">🏨 Hotels</option>' +
                            '<option value="Homestay">🏡 Homestays</option>' +
                            '<option value="Train">🚆 Trains</option>' +
                            '<option value="Bus">🚌 Buses</option>' +
                            '<option value="Cab">🚕 Cabs</option>' +
                        '</select>' +
                        '<button class="card-btn" onclick="exploreDestination(\'' + encodedName + '\', \'srv-' + index + '\', this)">Explore</button>' +
                    '</div>' +
                '</div>';
        });
        grid.innerHTML = cardsHtml;

        function exploreDestination(encodedDest, selectId, btn) {
            btn.disabled = true;
            btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Loading...';
            const service = document.getElementById(selectId).value;
            window.location.href = 'SearchServlet?origin=Delhi&duration=5&travelClass=Economy&destination=' + encodedDest + '&serviceType=' + encodeURIComponent(service);
        }

        document.getElementById('main-search-form').addEventListener('submit', function (event) {
            const destInput = document.getElementById('destinationInput');
            const durationInput = document.getElementById('durationInput');
            const errorBox = document.getElementById('searchErrorMsg');

            destInput.closest('.input-box').classList.remove('input-invalid');
            durationInput.closest('.input-box').classList.remove('input-invalid');
            errorBox.classList.remove('is-visible');
            errorBox.textContent = '';

            const destVal = destInput.value.trim();
            const daysVal = parseInt(durationInput.value, 10);

            if (!destVal) {
                destInput.closest('.input-box').classList.add('input-invalid');
                errorBox.textContent = 'Please enter a destination city or property.';
                errorBox.classList.add('is-visible');
                event.preventDefault();
                return;
            }

            if (isNaN(daysVal) || daysVal < 1 || daysVal > 30) {
                durationInput.closest('.input-box').classList.add('input-invalid');
                errorBox.textContent = 'Trip duration must be between 1 and 30 days.';
                errorBox.classList.add('is-visible');
                event.preventDefault();
                return;
            }

            const searchBtn = document.getElementById('searchBtn');
            searchBtn.disabled = true;
            searchBtn.classList.add('is-loading');
            searchBtn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Searching...';
        });

        async function openHistoryModal() {
            const modal = document.getElementById("historyModal");
            const container = document.getElementById("historyContent");
            modal.style.display = "flex";
            container.innerHTML = '<div class="loading-state"><i class="fa-solid fa-spinner fa-spin"></i> Loading your trips and transactions...</div>';

            try {
                const response = await fetch("HistoryServlet", { credentials: "same-origin" });
                if (response.status === 401) {
                    window.location.href = "login.jsp";
                    return;
                }
                const data = await response.json();
                if (!response.ok || !data.success) {
                    throw new Error(data.error || "Unable to load history");
                }

                const txs = data.transactions || [];
                const bookings = data.bookings || [];
                if (txs.length === 0 && bookings.length === 0) {
                    container.innerHTML = "<p class='history-meta'>No trips or transactions found yet.</p>";
                    return;
                }

                let html = "";
                txs.forEach(function (tx) {
                    html +=
                        '<div class="history-item">' +
                            '<b>' + escapeHtml(tx.itemName || "Travel Booking") + '</b><br>' +
                            '<span class="history-meta">' +
                                'Transaction ID: ' + escapeHtml(tx.paymentId) + ' | ' +
                                'Amount: ₹' + escapeHtml(tx.amount) + ' | ' +
                                'Status: <b class="status-success">' + escapeHtml(tx.status) + '</b>' +
                            '</span>' +
                        '</div>';
                });
                bookings.forEach(function (b) {
                    html +=
                        '<div class="history-item">' +
                            '<b>' + escapeHtml(b.destination || "Trip") + '</b><br>' +
                            '<span class="history-meta">' +
                                'Booking #' + escapeHtml(b.id) + ' | Status: <b>' + escapeHtml(b.status) + '</b>' +
                            '</span>' +
                        '</div>';
                });
                container.innerHTML = html;
            } catch (e) {
                container.innerHTML = '<div class="alert-error is-visible">' + escapeHtml(e.message) + '</div>';
            }
        }

        function switchTab(service, label1, label2, tabEl) {
            document.querySelectorAll('.widget-nav-item').forEach(function (t) {
                t.classList.remove('active');
            });
            if (tabEl) {
                tabEl.classList.add('active');
            }

            document.getElementById('serviceType').value = service;
            document.getElementById('lbl-origin').innerText = label1;
            document.getElementById('lbl-dest').innerText = label2;

            const classSelect = document.getElementById("classType");
            if (classSelect) {
                classSelect.innerHTML = "";
                let options = [];

                if (service === 'Flight') {
                    options = ['Economy', 'Business', 'First Class'];
                } else if (service === 'Hotel' || service === 'Homestay') {
                    options = ['Premium', 'Budget'];
                } else if (service === 'Train') {
                    options = ['General', '1AC', '2AC', '3AC', 'Sleeper Class'];
                } else if (service === 'Cab') {
                    options = ['Premium', 'Economy', 'Sharing Taxi'];
                } else if (service === 'Bus') {
                    options = ['Sleeper', 'Non-Sleeper'];
                }

                options.forEach(function (opt) {
                    const el = document.createElement("option");
                    el.value = opt;
                    el.innerText = opt;
                    classSelect.appendChild(el);
                });
            }
        }

        function toggleChatWindow() {
            const win = document.getElementById('chatWindow');
            win.style.display = win.style.display === 'block' ? 'none' : 'block';
        }

        document.getElementById('chatInput').addEventListener('keydown', function (event) {
            if (event.key === 'Enter') {
                event.preventDefault();
                askGemini();
            }
        });

        async function askGemini() {
            const inputEl = document.getElementById("chatInput");
            const sendBtn = document.getElementById("chatSendBtn");
            const input = inputEl.value.trim();
            if (!input) return;

            const chatBody = document.getElementById("chatBody");
            const loadingId = "loadingMsg-" + Date.now();
            chatBody.innerHTML +=
                '<div class="user-msg">' + escapeHtml(input) + '</div>' +
                '<div class="bot-msg" id="' + loadingId + '"><i class="fa-solid fa-spinner fa-spin"></i> Thinking...</div>';
            inputEl.value = "";
            inputEl.disabled = true;
            sendBtn.disabled = true;
            sendBtn.textContent = "...";
            chatBody.scrollTop = chatBody.scrollHeight;

            const controller = new AbortController();
            const timeoutId = setTimeout(function () {
                controller.abort();
            }, 10000);

            try {
                const response = await fetch("ItineraryServlet", {
                    method: "POST",
                    credentials: "same-origin",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ mode: "chat", message: input }),
                    signal: controller.signal
                });

                const data = await response.json();
                if (!response.ok || !data.success) {
                    throw new Error(data.error || "Unable to reach AI Travel Assistant");
                }

                const loading = document.getElementById(loadingId);
                if (loading) loading.remove();

                const aiResponse = formatAiText(data.content || "");
                chatBody.innerHTML += '<div class="bot-msg">' + aiResponse + '</div>';
                chatBody.scrollTop = chatBody.scrollHeight;
            } catch (e) {
                const loading = document.getElementById(loadingId);
                const errMsg = e && e.name === "AbortError"
                    ? "Request timed out. Switching to offline suggestions: try Goa, Paris, Dubai, or Tokyo."
                    : (e && e.message ? e.message : "Unable to reach assistant.");
                if (loading) {
                    loading.innerHTML = '<b style="color:#c62828;">Assistant Notice:</b> ' + escapeHtml(errMsg);
                }
            } finally {
                clearTimeout(timeoutId);
                inputEl.disabled = false;
                sendBtn.disabled = false;
                sendBtn.textContent = "SEND";
                inputEl.focus();
            }
        }
    </script>
</body>
</html>
