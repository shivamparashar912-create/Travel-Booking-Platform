<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.Travel.util.HtmlEscapeUtil" %>
<%
    if (session.getAttribute("loggedUser") == null) {
        response.sendRedirect("login.jsp");
        return;
    }

    String serviceType = request.getParameter("serviceType");
    if (serviceType == null || serviceType.isBlank()) serviceType = "Flight";

    String destination = request.getParameter("destination");
    if (destination == null || destination.isBlank()) destination = "Goa";

    String durationStr = request.getParameter("duration");
    if (durationStr == null || durationStr.isBlank()) durationStr = "5";
%>
<!DOCTYPE html>
<html>
<head>
    <title>Results - TravelPlatform</title>
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <!-- REAL RAZORPAY SCRIPT -->
    <script src="https://checkout.razorpay.com/v1/checkout.js"></script>
    <style>
        body { font-family: 'Segoe UI', Tahoma, sans-serif; background-color: #f2f2f2; margin: 0; }
        .navbar { background: #002b5c; padding: 20px 40px; display: flex; justify-content: space-between; align-items: center; color: white; }
        .back-btn { background: #d32f2f; color: white; padding: 10px 20px; border-radius: 5px; text-decoration: none; font-weight: bold; }

        .layout-container { display: flex; max-width: 1300px; margin: 30px auto; gap: 20px; padding: 0 20px; }

        .sidebar { width: 250px; background: white; padding: 20px; border-radius: 10px; box-shadow: 0 4px 10px rgba(0,0,0,0.1); height: fit-content; }
        .sidebar h3 { margin-top: 0; border-bottom: 2px solid #002b5c; padding-bottom: 10px; }
        .filter-group { margin-bottom: 20px; }
        .filter-group label { display: block; font-weight: bold; margin-bottom: 8px; color: #444; }
        .filter-group select { width: 100%; padding: 10px; border-radius: 5px; border: 1px solid #ccc; font-size: 14px; outline: none; }

        .main-content { flex: 1; }
        .ai-banner { background: #e3f2fd; border: 1px solid #90caf9; padding: 20px; border-radius: 10px; margin-bottom: 20px; box-shadow: 0 2px 8px rgba(0,0,0,0.05); }
        .ai-banner h4 { margin: 0 0 10px 0; color: #1565c0; font-size: 18px; }

        .result-card { background: white; padding: 20px; border-radius: 10px; margin-bottom: 15px; display: flex; justify-content: space-between; align-items: center; box-shadow: 0 2px 8px rgba(0,0,0,0.1); transition: 0.2s; }
        .result-card:hover { transform: translateY(-3px); box-shadow: 0 5px 15px rgba(0,0,0,0.15); }
        .result-info h3 { margin: 0 0 5px 0; color: #333; display: flex; align-items: center; gap: 10px; }
        .result-info p { margin: 0; color: #666; }
        .sold-out-badge { background: #ffebee; color: #c62828; padding: 3px 8px; border-radius: 4px; font-size: 12px; font-weight: bold; }

        .price-section { text-align: right; }
        .price-section h2 { margin: 0 0 10px 0; color: #d32f2f; }
        .book-btn { background: #2196f3; color: white; border: none; padding: 10px 25px; border-radius: 20px; font-weight: bold; cursor: pointer; font-size: 14px; }
        .book-btn:disabled { background: #ccc; cursor: not-allowed; }
    </style>
</head>
<body>

    <div class="navbar">
        <h2 style="margin:0;"><i class="fa-solid fa-plane-departure"></i> TravelPlatform</h2>
        <a href="dashboard.jsp" class="back-btn"><i class="fa-solid fa-arrow-left"></i> BACK TO HOME</a>
    </div>

    <div class="layout-container">
        <!-- Sidebar Filters -->
        <div class="sidebar">
            <h3>Refine Search</h3>
            <div class="filter-group">
                <label>Sort by Price</label>
                <select id="priceFilter" onchange="applyFilters()">
                    <option value="none">Recommended</option>
                    <option value="low">Price: Low to High</option>
                    <option value="high">Price: High to Low</option>
                </select>
            </div>
            <div class="filter-group">
                <label>Availability</label>
                <select id="availFilter" onchange="applyFilters()">
                    <option value="all">Show All</option>
                    <option value="available">Available Only</option>
                </select>
            </div>
        </div>

        <!-- Main Content Area -->
        <div class="main-content">
            <h2 style="margin-top:0;">Available <%= HtmlEscapeUtil.escapeHtml(serviceType) %>s for <%= HtmlEscapeUtil.escapeHtml(destination) %></h2>

            <div class="ai-banner">
                <h4><i class="fa-solid fa-wand-magic-sparkles"></i> Live <%= HtmlEscapeUtil.escapeHtml(durationStr) %>-Day AI Itinerary &amp; Route Map</h4>
                <div id="ai-body" style="line-height:1.6;">Generating custom itinerary... <i class="fa-solid fa-spinner fa-spin"></i></div>
            </div>

            <div id="resultsList"></div>
        </div>
    </div>

    <script>
        const currentService = "<%= HtmlEscapeUtil.escapeJs(serviceType) %>";
        const targetDest = "<%= HtmlEscapeUtil.escapeJs(destination) %>";
        const tripDays = parseInt("<%= HtmlEscapeUtil.escapeJs(durationStr) %>", 10) || 5;

        // 1. DUMMY DATABASE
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

        // 2. FILTER & RENDER
        function applyFilters() {
            let activeList = database[currentService] || database["Flight"];
            const priceMode = document.getElementById("priceFilter").value;
            const availMode = document.getElementById("availFilter").value;

            let filtered = activeList.filter(item => {
                if (availMode === 'available' && !item.available) return false;
                return true;
            });

            if (priceMode === 'low') filtered.sort((a, b) => a.price - b.price);
            else if (priceMode === 'high') filtered.sort((a, b) => b.price - a.price);

            const container = document.getElementById("resultsList");
            container.innerHTML = "";

            if (filtered.length === 0) {
                container.innerHTML = "<h3>No results match your filters.</h3>";
                return;
            }

            filtered.forEach(item => {
                let badge = !item.available ? `<span class="sold-out-badge">SOLD OUT</span>` : "";
                let btnAttr = !item.available
                    ? "disabled"
                    : `data-item-name="${escapeHtml(item.name)}" data-item-price="${Number(item.price)}"`;
                let btnText = !item.available ? "UNAVAILABLE" : "BOOK NOW";

                container.innerHTML += `
                    <div class="result-card">
                        <div class="result-info">
                            <h3><i class="fa-solid fa-star" style="color:#ffc107; font-size:16px;"></i> ${escapeHtml(item.name)} ${badge}</h3>
                            <p>${escapeHtml(item.desc)}</p>
                        </div>
                        <div class="price-section">
                            <h2>₹${Number(item.price)}</h2>
                            <button class="book-btn" ${btnAttr}>${btnText}</button>
                        </div>
                    </div>
                `;
            });
        }

        document.getElementById("resultsList").addEventListener("click", function (event) {
            const btn = event.target.closest(".book-btn");
            if (!btn || btn.disabled) return;
            const itemName = btn.getAttribute("data-item-name");
            const price = parseInt(btn.getAttribute("data-item-price"), 10);
            if (itemName && price > 0) {
                payWithRazorpay(itemName, price);
            }
        });

        // 3. SERVER-SIDE ORDER + HMAC-SHA256 VERIFIED RAZORPAY INTEGRATION
        async function payWithRazorpay(itemName, price) {
            try {
                const orderRes = await fetch("PaymentServlet", {
                    method: "POST",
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
                    alert("Could not start payment: " + (orderData.error || "Unknown error"));
                    return;
                }

                var options = {
                    "key": orderData.keyId,
                    "amount": orderData.amount,
                    "currency": orderData.currency,
                    "order_id": orderData.orderId,
                    "name": "TravelPlatform",
                    "description": "Booking: " + itemName,
                    "image": "https://cdn-icons-png.flaticon.com/512/3125/3125713.png",
                    "handler": async function (response) {
                        const verifyRes = await fetch("PaymentServlet", {
                            method: "POST",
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
                            alert("Payment Verification Failed: " + (verifyData.error || "Invalid signature"));
                            return;
                        }

                        alert("Payment Verified & Booking Confirmed!\nTransaction ID: " + response.razorpay_payment_id);
                        window.location.href = "dashboard.jsp";
                    },
                    "prefill": {
                        "email": orderData.userEmail || ""
                    },
                    "theme": {
                        "color": "#002b5c"
                    }
                };
                var rzp1 = new Razorpay(options);
                rzp1.on('payment.failed', function (response) {
                    alert("Payment Failed. Reason: " + response.error.description);
                });
                rzp1.open();
            } catch (e) {
                alert("Payment initialization failed: " + e.message);
            }
        }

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

        // 4. SERVER-SIDE GEMINI ITINERARY WITH OFFLINE FALLBACK
        async function loadItinerary() {
            const aiBody = document.getElementById("ai-body");
            try {
                const response = await fetch("ItineraryServlet", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({
                        mode: "itinerary",
                        destination: targetDest,
                        serviceType: currentService,
                        duration: tripDays
                    })
                });

                const data = await response.json();
                if (!response.ok || !data.success) {
                    throw new Error(data.error || "Unable to load itinerary");
                }

                const formatted = formatItineraryHtml(data.content || "");
                if (data.fallback) {
                    const notice = escapeHtml(data.notice || "High Demand: Instantly switched to Offline Guide");
                    aiBody.innerHTML = `
                        <div style="color:#d32f2f; font-weight:bold; margin-bottom:10px;">
                            <i class="fa-solid fa-triangle-exclamation"></i> ${notice}
                        </div>
                        <p style="margin-top:0;">${formatted}</p>
                    `;
                } else {
                    aiBody.innerHTML = formatted;
                }
            } catch (e) {
                aiBody.innerHTML = `<div style="color:#d32f2f; font-weight:bold;">Unable to load itinerary right now. Please try again.</div>`;
            }
        }

        // Initialize page
        applyFilters();
        loadItinerary();
    </script>
</body>
</html>