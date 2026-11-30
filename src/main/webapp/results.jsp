<%@ page contentType="text/html;charset=UTF-8" language="java" isELIgnored="true" %>
<%@ page import="com.Travel.util.HtmlEscapeUtil" %>
<%
    if (session.getAttribute("loggedUser") == null) {
        response.sendRedirect("login.jsp");
        return;
    }

    String serviceType = (String) request.getAttribute("serviceType");
    if (serviceType == null || serviceType.isBlank()) {
        serviceType = request.getParameter("serviceType");
    }
    if (serviceType == null || serviceType.isBlank()) serviceType = "Flight";

    String destination = (String) request.getAttribute("destination");
    if (destination == null || destination.isBlank()) {
        destination = request.getParameter("destination");
    }
    if (destination == null || destination.isBlank()) destination = "Goa";

    String durationStr = (String) request.getAttribute("duration");
    if (durationStr == null || durationStr.isBlank()) {
        durationStr = request.getParameter("duration");
    }
    if (durationStr == null || durationStr.isBlank()) durationStr = "5";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Results - TravelPlatform</title>
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <link rel="stylesheet" href="css/style.css">
    <script>
        (function () {
            if (localStorage.getItem('travelPlatformTheme') === 'dark') {
                document.documentElement.setAttribute('data-theme', 'dark');
            }
        })();
    </script>
    <script src="https://checkout.razorpay.com/v1/checkout.js"></script>
</head>
<body>

    <div class="navbar navbar-solid">
        <h2 class="brand-title"><i class="fa-solid fa-plane-departure"></i> TravelPlatform</h2>
        <div class="nav-links">
            <button type="button" id="themeToggleBtn" class="theme-toggle-btn" onclick="toggleTheme()" aria-label="Toggle dark mode">
                <i class="fa-solid fa-moon"></i> <span>Dark</span>
            </button>
            <a href="dashboard.jsp" class="back-btn"><i class="fa-solid fa-arrow-left"></i> BACK TO HOME</a>
        </div>
    </div>

    <div class="layout-container">
        <!-- Sidebar Filters -->
        <div class="sidebar">
            <h3>Refine Search</h3>
            <div class="filter-group">
                <label for="textSearchInput">Search Listings</label>
                <input type="text" id="textSearchInput" class="filter-input" placeholder="e.g. Vistara, Non-Stop, AC" oninput="applyFilters()">
            </div>
            <div class="filter-group">
                <label>Price Range (₹)</label>
                <div class="price-range-row">
                    <input type="number" id="minPriceInput" class="filter-input" placeholder="Min" min="0" oninput="applyFilters()">
                    <input type="number" id="maxPriceInput" class="filter-input" placeholder="Max" min="0" oninput="applyFilters()">
                </div>
            </div>
            <div class="filter-group">
                <label for="priceFilter">Sort by Price</label>
                <select id="priceFilter" onchange="applyFilters()">
                    <option value="none">Recommended</option>
                    <option value="low">Price: Low to High</option>
                    <option value="high">Price: High to Low</option>
                </select>
            </div>
            <div class="filter-group">
                <label for="availFilter">Availability</label>
                <select id="availFilter" onchange="applyFilters()">
                    <option value="all">Show All</option>
                    <option value="available">Available Only</option>
                </select>
            </div>
            <button type="button" class="reset-filter-btn" onclick="resetFilters()">Reset Filters</button>
        </div>

        <!-- Main Content Area -->
        <div class="main-content">
            <h2 class="results-heading">Available <%= HtmlEscapeUtil.escapeHtml(serviceType) %>s for <%= HtmlEscapeUtil.escapeHtml(destination) %></h2>

            <div class="ai-banner">
                <h4><i class="fa-solid fa-wand-magic-sparkles"></i> Live <%= HtmlEscapeUtil.escapeHtml(durationStr) %>-Day AI Itinerary &amp; Route Map</h4>
                <div id="ai-body" class="ai-body">Generating custom itinerary... <i class="fa-solid fa-spinner fa-spin"></i></div>
            </div>

            <div id="paymentStatus" class="alert-error"></div>
            <div id="resultsList"></div>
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

        const currentService = "<%= HtmlEscapeUtil.escapeJs(serviceType) %>";
        const targetDest = "<%= HtmlEscapeUtil.escapeJs(destination) %>";
        const tripDays = parseInt("<%= HtmlEscapeUtil.escapeJs(durationStr) %>", 10) || 5;

        function escapeHtml(str) {
            return String(str)
                .replace(/&/g, "&amp;")
                .replace(/</g, "&lt;")
                .replace(/>/g, "&gt;")
                .replace(/"/g, "&quot;")
                .replace(/'/g, "&#39;");
        }

        function formatItineraryHtml(text) {
            return escapeHtml(text)
                .replace(/\*\*(.*?)\*\*/g, '<b>$1</b>')
                .replace(/\n/g, '<br>');
        }

        const database = {
            Flight: [
                { name: "Vistara Airlines", desc: "08:30 AM - Non-Stop", price: 5400, available: true },
                { name: "Air India", desc: "11:15 AM - 1-Stop", price: 4800, available: true },
                { name: "IndiGo", desc: "04:00 PM - Non-Stop", price: 3900, available: true },
                { name: "SpiceJet", desc: "06:20 AM - Non-Stop", price: 3200, available: false },
                { name: "Akasa Air", desc: "01:10 PM - 1-Stop", price: 4100, available: true },
                { name: "Vistara Premium", desc: "09:00 AM - Non-Stop", price: 8500, available: true },
                { name: "Air India Express", desc: "10:30 PM - Non-Stop", price: 3600, available: true },
                { name: "IndiGo Red-Eye", desc: "02:00 AM - Non-Stop", price: 2900, available: true },
                { name: "SpiceJet Max", desc: "05:45 PM - 1-Stop", price: 4700, available: false },
                { name: "AirAsia India", desc: "07:30 AM - Non-Stop", price: 3800, available: true }
            ],
            Hotel: [
                { name: "Taj Exotica", desc: "5-Star Luxury Resort", price: 15400, available: true },
                { name: "Marriott Suites", desc: "Premium City Center", price: 12000, available: true },
                { name: "Radisson Blu", desc: "4-Star Business Hotel", price: 8500, available: false },
                { name: "Holiday Inn", desc: "Family Friendly", price: 5500, available: true },
                { name: "Novotel", desc: "Modern & Sleek", price: 7200, available: true },
                { name: "Hyatt Regency", desc: "Luxury Experience", price: 18000, available: true },
                { name: "Lemon Tree", desc: "Budget Premium", price: 4000, available: true },
                { name: "ITC Grand", desc: "Heritage Style", price: 14500, available: false },
                { name: "Ibis Styles", desc: "Economy & Comfort", price: 3500, available: true },
                { name: "The Leela", desc: "Ultra Luxury", price: 22000, available: true }
            ],
            Homestay: [
                { name: "Cozy Hill Cabin", desc: "Scenic Views, 2BHK", price: 4500, available: true },
                { name: "Seaside Retreat", desc: "Beachfront Villa", price: 8500, available: true },
                { name: "Heritage Haveli", desc: "Cultural Experience", price: 6000, available: false },
                { name: "Urban Loft", desc: "City Center, Modern", price: 3500, available: true },
                { name: "Farmhouse Stay", desc: "Nature & Animals", price: 5000, available: true },
                { name: "Mountain Chalet", desc: "Fireplace included", price: 9200, available: true },
                { name: "Riverside Cottage", desc: "Peaceful & Quiet", price: 4800, available: true },
                { name: "Bamboo Treehouse", desc: "Unique Experience", price: 7500, available: false },
                { name: "Desert Camp", desc: "Tents & Bonfire", price: 5500, available: true },
                { name: "Backwater Houseboat", desc: "Floating Home", price: 12000, available: true }
            ],
            Train: [
                { name: "Rajdhani Express", desc: "1AC / 2AC / 3AC", price: 2800, available: true },
                { name: "Shatabdi Express", desc: "CC / EC", price: 1500, available: true },
                { name: "Vande Bharat", desc: "High-Speed CC", price: 1800, available: false },
                { name: "Duronto Express", desc: "Non-Stop Premium", price: 2400, available: true },
                { name: "Garib Rath", desc: "Economy 3AC", price: 900, available: true },
                { name: "Sampark Kranti", desc: "Superfast Express", price: 1200, available: true },
                { name: "Mail/Express", desc: "Sleeper / General", price: 450, available: true },
                { name: "Tejas Express", desc: "Premium AC", price: 2100, available: false },
                { name: "Jan Shatabdi", desc: "Non-AC / AC Seating", price: 600, available: true },
                { name: "Humsafar Express", desc: "Premium 3AC", price: 1600, available: true }
            ],
            Bus: [
                { name: "Volvo Multi-Axle AC", desc: "Sleeper", price: 1800, available: true },
                { name: "Scania Semi-Sleeper", desc: "AC Seating", price: 1200, available: true },
                { name: "State Roadways", desc: "Non-AC General", price: 450, available: true },
                { name: "SRS Travels", desc: "Premium Sleeper", price: 2100, available: false },
                { name: "RedBus SmartBus", desc: "AC Sleeper + WiFi", price: 1900, available: true },
                { name: "VRL Logistics", desc: "Semi-Sleeper", price: 1100, available: true },
                { name: "Orange Tours", desc: "AC Sleeper", price: 2000, available: true },
                { name: "Kallada Travels", desc: "Multi-Axle AC", price: 1700, available: false },
                { name: "Chartered Bus", desc: "AC Seating", price: 950, available: true },
                { name: "Neeta Travels", desc: "AC Sleeper", price: 1850, available: true }
            ],
            Cab: [
                { name: "Uber Premium", desc: "Sedan / SUV", price: 1200, available: true },
                { name: "Ola Mini", desc: "Hatchback", price: 800, available: true },
                { name: "MakeMyTrip Outstation", desc: "Toyota Innova", price: 3500, available: true },
                { name: "Savaari Cabs", desc: "Intercity Sedan", price: 2800, available: false },
                { name: "Local Shared Taxi", desc: "Economy Sharing", price: 400, available: true },
                { name: "Uber XL", desc: "6-Seater SUV", price: 1800, available: true },
                { name: "Ola Prime Sedan", desc: "Comfort + WiFi", price: 1000, available: true },
                { name: "Meru Cabs", desc: "Airport Transfer", price: 1500, available: false },
                { name: "Zoomcar", desc: "Self-Drive SUV", price: 4500, available: true },
                { name: "BluSmart EV", desc: "Electric Sedan", price: 900, available: true }
            ]
        };

        function resetFilters() {
            document.getElementById("textSearchInput").value = "";
            document.getElementById("minPriceInput").value = "";
            document.getElementById("maxPriceInput").value = "";
            document.getElementById("priceFilter").value = "none";
            document.getElementById("availFilter").value = "all";
            applyFilters();
        }

        function applyFilters() {
            const activeList = database[currentService] || database["Flight"];
            const priceMode = document.getElementById("priceFilter").value;
            const availMode = document.getElementById("availFilter").value;
            const textQuery = (document.getElementById("textSearchInput").value || "").trim().toLowerCase();
            const minRaw = document.getElementById("minPriceInput").value;
            const maxRaw = document.getElementById("maxPriceInput").value;
            const minPrice = minRaw !== "" ? parseInt(minRaw, 10) : null;
            const maxPrice = maxRaw !== "" ? parseInt(maxRaw, 10) : null;

            const filtered = activeList.filter(function (item) {
                if (availMode === 'available' && !item.available) return false;
                if (minPrice !== null && !isNaN(minPrice) && item.price < minPrice) return false;
                if (maxPrice !== null && !isNaN(maxPrice) && item.price > maxPrice) return false;
                if (textQuery) {
                    const haystack = (item.name + " " + item.desc).toLowerCase();
                    if (haystack.indexOf(textQuery) === -1) return false;
                }
                return true;
            });

            if (priceMode === 'low') filtered.sort(function (a, b) { return a.price - b.price; });
            else if (priceMode === 'high') filtered.sort(function (a, b) { return b.price - a.price; });

            const container = document.getElementById("resultsList");
            if (filtered.length === 0) {
                container.innerHTML = "<h3>No results match your filters.</h3>";
                return;
            }

            let cardsHtml = "";
            filtered.forEach(function (item) {
                const badge = !item.available ? '<span class="sold-out-badge">SOLD OUT</span>' : "";
                const btnAttr = !item.available
                    ? 'disabled'
                    : 'data-item-name="' + escapeHtml(item.name) + '" data-item-price="' + Number(item.price) + '"';
                const btnText = !item.available ? "UNAVAILABLE" : "BOOK NOW";

                cardsHtml +=
                    '<div class="result-card">' +
                        '<div class="result-info">' +
                            '<h3><i class="fa-solid fa-star result-star"></i> ' + escapeHtml(item.name) + ' ' + badge + '</h3>' +
                            '<p>' + escapeHtml(item.desc) + '</p>' +
                        '</div>' +
                        '<div class="price-section">' +
                            '<h2>₹' + Number(item.price) + '</h2>' +
                            '<button class="book-btn" ' + btnAttr + '>' + btnText + '</button>' +
                        '</div>' +
                    '</div>';
            });
            container.innerHTML = cardsHtml;
        }

        function setPaymentBanner(message, isError) {
            const banner = document.getElementById("paymentStatus");
            if (!message) {
                banner.className = "alert-error";
                banner.textContent = "";
                return;
            }
            banner.className = isError ? "alert-error is-visible" : "alert-success";
            banner.textContent = message;
        }

        function setButtonLoading(btn, loading) {
            if (!btn) return;
            if (loading) {
                btn.disabled = true;
                btn.classList.add("is-loading");
                btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Processing...';
            } else {
                btn.disabled = false;
                btn.classList.remove("is-loading");
                btn.textContent = "BOOK NOW";
            }
        }

        document.getElementById("resultsList").addEventListener("click", function (event) {
            const btn = event.target.closest(".book-btn");
            if (!btn || btn.disabled) return;
            const itemName = btn.getAttribute("data-item-name");
            const price = parseInt(btn.getAttribute("data-item-price"), 10);
            if (itemName && price > 0) {
                payWithRazorpay(itemName, price, btn);
            }
        });

        async function payWithRazorpay(itemName, price, triggerBtn) {
            setPaymentBanner("", false);
            setButtonLoading(triggerBtn, true);

            try {
                const orderRes = await fetch("PaymentServlet", {
                    method: "POST",
                    credentials: "same-origin",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({
                        action: "createOrder",
                        itemName: itemName,
                        amount: price
                    })
                });

                if (orderRes.status === 401) {
                    window.location.href = "login.jsp";
                    return;
                }

                const orderData = await orderRes.json();
                if (!orderRes.ok || !orderData.success) {
                    setButtonLoading(triggerBtn, false);
                    setPaymentBanner("Could not start payment: " + (orderData.error || "Unknown error"), true);
                    return;
                }

                const options = {
                    "key": orderData.keyId,
                    "amount": orderData.amount,
                    "currency": orderData.currency,
                    "order_id": orderData.orderId,
                    "name": "TravelPlatform",
                    "description": "Booking: " + itemName,
                    "image": "https://cdn-icons-png.flaticon.com/512/3125/3125713.png",
                    "handler": async function (response) {
                        setPaymentBanner("Verifying payment signature with server...", false);
                        try {
                            const verifyRes = await fetch("PaymentServlet", {
                                method: "POST",
                                credentials: "same-origin",
                                headers: { "Content-Type": "application/json" },
                                body: JSON.stringify({
                                    action: "verify",
                                    itemName: itemName,
                                    amount: price,
                                    razorpay_order_id: response.razorpay_order_id,
                                    razorpay_payment_id: response.razorpay_payment_id,
                                    razorpay_signature: response.razorpay_signature
                                })
                            });

                            const verifyData = await verifyRes.json();
                            if (!verifyRes.ok || !verifyData.success) {
                                setButtonLoading(triggerBtn, false);
                                setPaymentBanner("Payment Verification Failed: " + (verifyData.error || "Invalid signature"), true);
                                return;
                            }

                            alert("Payment Verified & Booking Confirmed!\nTransaction ID: " + response.razorpay_payment_id);
                            window.location.href = "dashboard.jsp";
                        } catch (err) {
                            setButtonLoading(triggerBtn, false);
                            setPaymentBanner("Payment verification error: " + err.message, true);
                        }
                    },
                    "modal": {
                        "ondismiss": function () {
                            setButtonLoading(triggerBtn, false);
                        }
                    },
                    "prefill": {
                        "email": orderData.userEmail || ""
                    },
                    "theme": {
                        "color": "#002b5c"
                    }
                };
                const rzp1 = new Razorpay(options);
                rzp1.on('payment.failed', function (response) {
                    setButtonLoading(triggerBtn, false);
                    setPaymentBanner("Payment Failed: " + response.error.description, true);
                });
                rzp1.open();
            } catch (e) {
                setButtonLoading(triggerBtn, false);
                setPaymentBanner("Payment initialization failed: " + e.message, true);
            }
        }

        function buildClientFallbackItinerary(destination, serviceType, days) {
            const safeDays = Math.max(1, Math.min(days || 5, 30));
            const guides = {
                "goa": [
                    "Arrive via " + serviceType + ", relax at Baga Beach & enjoy local seafood.",
                    "Rent a scooter, visit Fort Aguada and Chapora Fort.",
                    "Trek to Dudhsagar Waterfalls and explore spice plantations.",
                    "Visit the Basilica of Bom Jesus in Old Goa.",
                    "Morning shopping at Anjuna Flea Market, departure."
                ],
                "maldives": [
                    "Arrive via " + serviceType + " & speedboat transfer to your overwater villa.",
                    "Morning snorkeling at Banana Reef.",
                    "Relaxing spa day and sunset dolphin cruise.",
                    "Submarine tour and beachside BBQ dinner.",
                    "Morning leisure and departure to Male."
                ],
                "dubai": [
                    "Arrive via " + serviceType + ", explore Dubai Mall & watch the Burj Khalifa fountains.",
                    "Afternoon Desert Safari with dune bashing and BBQ.",
                    "Visit the Palm Jumeirah and Atlantis waterpark.",
                    "Old Dubai tour (Gold Souk and Abra ride on Dubai Creek).",
                    "Shopping and departure."
                ],
                "bali": [
                    "Arrive via " + serviceType + ", check into Ubud, visit the Monkey Forest.",
                    "Early morning Mount Batur sunrise trek.",
                    "Explore the Tegallalang Rice Terraces.",
                    "Move to Seminyak, watch the sunset at Uluwatu Temple.",
                    "Beach day and departure."
                ],
                "paris": [
                    "Arrive via " + serviceType + " and evening Seine River Cruise.",
                    "Visit the Eiffel Tower and Arc de Triomphe.",
                    "Full day at the Louvre Museum and Notre-Dame.",
                    "Day trip to the Palace of Versailles.",
                    "Montmartre walk, Sacre-Coeur, and departure."
                ],
                "tokyo": [
                    "Arrive via " + serviceType + ", explore Shinjuku neon lights.",
                    "Shibuya Crossing and Meiji Shrine.",
                    "Morning at Tsukiji Outer Market, afternoon in Akihabara.",
                    "Visit Senso-ji Temple in Asakusa.",
                    "Tokyo Skytree and departure."
                ],
                "swiss alps": [
                    "Arrive via " + serviceType + " in Interlaken, walk by Lake Thun.",
                    "Train ride to Jungfraujoch (Top of Europe).",
                    "Cable car to Grindelwald First, cliff walk.",
                    "Explore Lauterbrunnen waterfalls.",
                    "Transfer to Zurich/Geneva for departure."
                ],
                "kerala": [
                    "Arrive via " + serviceType + " in Kochi, see the Chinese Fishing Nets.",
                    "Drive to Munnar, explore the tea gardens.",
                    "Jeep safari in Thekkady Wildlife Sanctuary.",
                    "Overnight stay on an Alleppey Houseboat.",
                    "Morning canoe ride, departure."
                ],
                "singapore": [
                    "Arrive via " + serviceType + ", visit Marina Bay Sands and Merlion Park.",
                    "Full day at Gardens by the Bay & Cloud Forest.",
                    "Sentosa Island & Universal Studios.",
                    "Night Safari at Singapore Zoo.",
                    "Shopping at Orchard Road, departure."
                ],
                "london": [
                    "Arrive via " + serviceType + ", ride the London Eye.",
                    "Buckingham Palace Guard Change, Westminster Abbey, Big Ben.",
                    "Explore the British Museum and Oxford Street.",
                    "Visit the Tower of London and Tower Bridge.",
                    "Hyde Park stroll, departure."
                ]
            };

            const template = guides[String(destination || "").trim().toLowerCase()];
            const selected = [];
            if (template) {
                if (safeDays === 1) {
                    selected.push(template[0]);
                } else if (safeDays <= template.length) {
                    for (let i = 0; i < safeDays - 1; i++) selected.push(template[i]);
                    selected.push(template[template.length - 1]);
                } else {
                    for (let i = 0; i < template.length - 1; i++) selected.push(template[i]);
                    for (let d = template.length; d < safeDays; d++) {
                        selected.push("Explore local neighborhoods, hidden gems, and cuisine in " + destination + ".");
                    }
                    selected.push(template[template.length - 1]);
                }
            } else {
                selected.push("Arrive in " + destination + " via " + serviceType + " and explore local landmarks.");
                for (let d = 2; d < safeDays; d++) {
                    selected.push("Full-day sightseeing tour of major attractions in " + destination + ".");
                }
                if (safeDays >= 2) {
                    selected.push("Local cuisine, shopping, and departure.");
                }
            }

            return selected.map(function (line, idx) {
                return "**Day " + (idx + 1) + ":** " + line;
            }).join("\n");
        }

        function renderFallbackItinerary(aiBody, notice, contentText) {
            const safeNotice = escapeHtml(notice || "High Demand: Instantly switched to Offline Guide");
            aiBody.innerHTML =
                '<div class="ai-fallback-notice">' +
                    '<i class="fa-solid fa-triangle-exclamation"></i> ' + safeNotice +
                '</div>' +
                '<p>' + formatItineraryHtml(contentText) + '</p>';
        }

        async function loadItinerary() {
            const aiBody = document.getElementById("ai-body");
            const controller = new AbortController();
            const timeoutId = setTimeout(function () {
                controller.abort();
            }, 10000);

            try {
                const response = await fetch("ItineraryServlet", {
                    method: "POST",
                    credentials: "same-origin",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({
                        mode: "itinerary",
                        destination: targetDest,
                        serviceType: currentService,
                        duration: tripDays
                    }),
                    signal: controller.signal
                });

                const data = await response.json();
                if (!response.ok || !data.success || !data.content) {
                    throw new Error((data && data.error) ? data.error : "Unable to load live itinerary");
                }

                if (data.fallback) {
                    renderFallbackItinerary(aiBody, data.notice, data.content);
                } else {
                    aiBody.innerHTML = formatItineraryHtml(data.content);
                }
            } catch (e) {
                const fallbackText = buildClientFallbackItinerary(targetDest, currentService, tripDays);
                renderFallbackItinerary(
                    aiBody,
                    "High Demand: Instantly switched to Offline Guide",
                    fallbackText
                );
            } finally {
                clearTimeout(timeoutId);
            }
        }

        applyFilters();
        loadItinerary();
    </script>
</body>
</html>
