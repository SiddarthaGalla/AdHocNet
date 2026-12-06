import os
import math
from PIL import Image, ImageDraw, ImageFont

# Destination directory
OUTPUT_DIR = r"s:\Personal\My Projects\AdHocNet\ui_images"
os.makedirs(OUTPUT_DIR, exist_ok=True)

# Theme Palette (CashPilot / RescueMesh aesthetic)
BG_COLOR = (12, 14, 17)            # #0C0E11 Obsidian canvas
SURFACE_COLOR = (18, 21, 25)       # #121519 Dark charcoal
CARD_BG = (22, 25, 30)             # #16191E Card container
CARD_BORDER = (39, 44, 54)         # #272C36 Subtle border
LAVENDER = (198, 181, 232)         # #C6B5E8 Soft lilac
ON_LAVENDER = (30, 22, 51)         # #1E1633 Dark violet text
MINT = (210, 244, 179)             # #D2F4B3 Soft lime/mint
ON_MINT = (26, 46, 14)             # #1A2E0E Dark green text
EMERGENCY_RED = (255, 99, 99)      # #FF6363 High-urgency crimson
EMERGENCY_BG = (45, 18, 20)        # #2D1214 Deep crimson container
TEXT_WHITE = (245, 246, 248)       # #F5F6F8 High-contrast white
TEXT_MUTED = (155, 161, 174)       # #9BA1AE Secondary text
TEXT_SUBTLE = (98, 104, 117)       # #626875 Timestamp/tertiary text
ACCENT_BLUE = (128, 202, 255)      # #80CAFF 2+ hop indicators

# Fonts loader
def get_font(family, size, bold=False):
    try:
        if family == "serif":
            path = r"C:\Windows\Fonts\georgiab.ttf" if bold else r"C:\Windows\Fonts\georgia.ttf"
        else:
            path = r"C:\Windows\Fonts\segoeuib.ttf" if bold else r"C:\Windows\Fonts\segoeui.ttf"
        return ImageFont.truetype(path, size)
    except Exception:
        return ImageFont.load_default()

# Canvas Dimensions (Phone Screen)
WIDTH = 1000
HEIGHT = 2050

def create_base_phone():
    img = Image.new("RGBA", (WIDTH, HEIGHT), BG_COLOR)
    draw = ImageDraw.Draw(img)
    
    # Status Bar
    font_status = get_font("sans", 24, bold=True)
    draw.text((60, 35), "11:31", fill=TEXT_WHITE, font=font_status)
    
    # Status Icons on Right (5G, Mesh icon, Battery 88%)
    draw.text((WIDTH - 240, 35), "5G  MESH  88%", fill=TEXT_WHITE, font=get_font("sans", 20, bold=True))
    draw.rectangle([WIDTH - 65, 40, WIDTH - 40, 56], outline=TEXT_WHITE, width=2)
    draw.rectangle([WIDTH - 63, 42, WIDTH - 47, 54], fill=MINT)
    draw.rectangle([WIDTH - 40, 45, WIDTH - 37, 51], fill=TEXT_WHITE)
    
    # Camera Island Pill at top center
    draw.rounded_rectangle([WIDTH//2 - 60, 28, WIDTH//2 + 60, 62], radius=16, fill=(0, 0, 0))
    draw.ellipse([WIDTH//2 + 25, 37, WIDTH//2 + 45, 53], fill=(20, 20, 25))
    
    return img, draw

def draw_bottom_dock(draw, active_tab="home"):
    # Floating Pill Dock at bottom
    dock_w = 440
    dock_h = 76
    x1 = (WIDTH - dock_w) // 2
    y1 = HEIGHT - 120
    x2 = x1 + dock_w
    y2 = y1 + dock_h
    
    # Shadow / Glow
    draw.rounded_rectangle([x1 - 2, y1 - 2, x2 + 2, y2 + 2], radius=38, fill=(30, 34, 42))
    draw.rounded_rectangle([x1, y1, x2, y2], radius=38, fill=CARD_BG, outline=CARD_BORDER, width=2)
    
    # Icons: Home (0), Radar (1), SOS Center (2), Topology (3), Analytics (4)
    tabs = ["home", "radar", "sos", "topology", "analytics"]
    centers = [x1 + 45 + i * 88 for i in range(5)]
    
    font_icon = get_font("sans", 22, bold=True)
    
    for i, tab in enumerate(tabs):
        cx = centers[i]
        cy = y1 + dock_h // 2
        is_active = (tab == active_tab)
        
        if tab == "sos":
            # Center Glowing SOS Button
            draw.ellipse([cx - 28, cy - 28, cx + 28, cy + 28], fill=LAVENDER if active_tab != "sos" else EMERGENCY_RED)
            draw.text((cx - 16, cy - 13), "✦", fill=ON_LAVENDER if active_tab != "sos" else TEXT_WHITE, font=get_font("sans", 24, bold=True))
        else:
            icon_char = "⌂" if tab == "home" else ("◎" if tab == "radar" else ("☊" if tab == "topology" else "☵"))
            color = MINT if is_active else TEXT_SUBTLE
            draw.text((cx - 10, cy - 15), icon_char, fill=color, font=font_icon)
            if is_active:
                draw.ellipse([cx - 3, cy + 18, cx + 3, cy + 24], fill=MINT)

# -------------------------------------------------------------
# SCREEN 1: HOME DASHBOARD
# -------------------------------------------------------------
def render_home_dashboard():
    img, draw = create_base_phone()
    
    # Top User Row
    draw.rounded_rectangle([60, 95, 230, 145], radius=25, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((80, 108), "✦ Alpha-Lead", fill=LAVENDER, font=get_font("sans", 18, bold=True))
    
    # Notification & Battery pills
    draw.rounded_rectangle([WIDTH - 240, 95, WIDTH - 60, 145], radius=25, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.ellipse([WIDTH - 225, 114, WIDTH - 213, 126], fill=MINT)
    draw.text((WIDTH - 200, 108), "88% Battery", fill=TEXT_WHITE, font=get_font("sans", 17, bold=True))
    
    # Header Section
    draw.text((60, 175), "Total Active Network  ·  All time", fill=TEXT_MUTED, font=get_font("sans", 18))
    draw.text((60, 210), "4 Connected Peers", fill=TEXT_WHITE, font=get_font("serif", 46, bold=True))
    draw.text((60, 275), "+3 Multi-Hop Nodes Reachable  ·  Zero Internet Required", fill=MINT, font=get_font("sans", 18, bold=True))
    
    # Sparkline chart container
    draw.rounded_rectangle([60, 320, WIDTH - 60, 520], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    # Chart waveform
    points = [
        (90, 480), (160, 450), (230, 460), (300, 410), (380, 430),
        (460, 370), (540, 400), (620, 360), (700, 380), (780, 340), (860, 350), (910, 370)
    ]
    for i in range(len(points) - 1):
        draw.line([points[i], points[i+1]], fill=LAVENDER, width=4)
        # Gradient area below
        draw.polygon([points[i], points[i+1], (points[i+1][0], 510), (points[i][0], 510)], fill=(32, 28, 42))
    for pt in points[::2]:
        draw.ellipse([pt[0]-4, pt[1]-4, pt[0]+4, pt[1]+4], fill=MINT)
    draw.text((90, 340), "Real-Time Mesh Radio Throughput (Pkts/sec)", fill=TEXT_MUTED, font=get_font("sans", 16, bold=True))
    
    # 2x2 Stat Tiles
    # Tile 1: Delivery Rate
    draw.rounded_rectangle([60, 545, WIDTH//2 - 15, 715], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.rounded_rectangle([85, 570, 160, 600], radius=12, fill=(26, 46, 14))
    draw.text((95, 575), "+1.2%", fill=MINT, font=get_font("sans", 15, bold=True))
    draw.text((85, 615), "Delivery Rate", fill=TEXT_MUTED, font=get_font("sans", 17))
    draw.text((85, 645), "98.4%", fill=TEXT_WHITE, font=get_font("serif", 36, bold=True))
    
    # Tile 2: Total Messages
    draw.rounded_rectangle([WIDTH//2 + 15, 545, WIDTH - 60, 715], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.rounded_rectangle([WIDTH//2 + 40, 570, WIDTH//2 + 130, 600], radius=12, fill=(26, 46, 14))
    draw.text((WIDTH//2 + 50, 575), "ACTIVE", fill=MINT, font=get_font("sans", 15, bold=True))
    draw.text((WIDTH//2 + 40, 615), "Transmitted", fill=TEXT_MUTED, font=get_font("sans", 17))
    draw.text((WIDTH//2 + 40, 645), "142 Msgs", fill=TEXT_WHITE, font=get_font("serif", 36, bold=True))
    
    # Tile 3: Avg Hop Count
    draw.rounded_rectangle([60, 735, WIDTH//2 - 15, 905], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.rounded_rectangle([85, 760, 185, 790], radius=12, fill=CARD_BORDER)
    draw.text((95, 765), "OPTIMAL", fill=LAVENDER, font=get_font("sans", 15, bold=True))
    draw.text((85, 805), "Average Hops", fill=TEXT_MUTED, font=get_font("sans", 17))
    draw.text((85, 835), "2.4 Hops", fill=TEXT_WHITE, font=get_font("serif", 36, bold=True))
    
    # Tile 4: Store & Forward Queue
    draw.rounded_rectangle([WIDTH//2 + 15, 735, WIDTH - 60, 905], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.rounded_rectangle([WIDTH//2 + 40, 760, WIDTH//2 + 125, 790], radius=12, fill=(26, 46, 14))
    draw.text((WIDTH//2 + 50, 765), "CLEAR", fill=MINT, font=get_font("sans", 15, bold=True))
    draw.text((WIDTH//2 + 40, 805), "Pending Store", fill=TEXT_MUTED, font=get_font("sans", 17))
    draw.text((WIDTH//2 + 40, 835), "0 In Queue", fill=TEXT_WHITE, font=get_font("serif", 36, bold=True))
    
    # Pastel Mint Announcement Card
    draw.rounded_rectangle([60, 930, WIDTH - 60, 1070], radius=24, fill=MINT)
    draw.text((90, 955), "✦ RescueMesh Autonomous Network", fill=ON_MINT, font=get_font("sans", 17, bold=True))
    draw.text((90, 990), "Mesh operating in P2P_CLUSTER mode. All 4 physical nodes", fill=ON_MINT, font=get_font("sans", 19, bold=True))
    draw.text((90, 1020), "relaying emergency traffic without base station access.", fill=ON_MINT, font=get_font("sans", 19, bold=True))
    draw.rounded_rectangle([WIDTH - 220, 965, WIDTH - 90, 1035], radius=30, fill=(0, 0, 0))
    draw.text((WIDTH - 180, 988), "View", fill=TEXT_WHITE, font=get_font("sans", 18, bold=True))
    
    # Emergency Quick Trigger Section
    draw.text((60, 1105), "Active Emergency Channels", fill=TEXT_WHITE, font=get_font("serif", 28, bold=True))
    
    channels = [
        ("Medical Urgent - Alpha Sector", "Dr. Vance (Medic) · 2 hops away", "CRITICAL", EMERGENCY_RED, EMERGENCY_BG),
        ("Search Team Delta - Landslide Area", "Delta Rescue · Access road surveyed", "STABLE", MINT, CARD_BG),
        ("Evac Zone Charlie - Staging Area", "Charlie Relay · Supply convoy standby", "STANDBY", LAVENDER, CARD_BG),
    ]
    
    y_card = 1150
    for title, sub, badge, bcolor, bg in channels:
        draw.rounded_rectangle([60, y_card, WIDTH - 60, y_card + 105], radius=22, fill=bg, outline=CARD_BORDER, width=1)
        draw.ellipse([85, y_card + 35, 120, y_card + 70], fill=bcolor)
        draw.text((97, y_card + 40), "✦", fill=(0, 0, 0), font=get_font("sans", 20, bold=True))
        draw.text((140, y_card + 25), title, fill=TEXT_WHITE, font=get_font("sans", 20, bold=True))
        draw.text((140, y_card + 58), sub, fill=TEXT_MUTED, font=get_font("sans", 16))
        # Badge
        draw.rounded_rectangle([WIDTH - 190, y_card + 35, WIDTH - 90, y_card + 70], radius=14, fill=(15, 18, 22))
        draw.text((WIDTH - 175, y_card + 42), badge, fill=bcolor, font=get_font("sans", 14, bold=True))
        y_card += 120
    
    draw_bottom_dock(draw, active_tab="home")
    img.save(os.path.join(OUTPUT_DIR, "01_home_dashboard.png"))

# -------------------------------------------------------------
# SCREEN 2: NETWORK TOPOLOGY VISUALIZER
# -------------------------------------------------------------
def render_network_topology():
    img, draw = create_base_phone()
    
    # Header
    draw.rounded_rectangle([60, 95, 130, 145], radius=25, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((85, 108), "←", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    draw.text((150, 108), "Network Topology Visualizer", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    
    draw.text((60, 175), "Real-Time Mesh Graph", fill=TEXT_WHITE, font=get_font("serif", 40, bold=True))
    draw.text((60, 230), "Dynamic ad hoc topology generated from physical radio connections", fill=TEXT_MUTED, font=get_font("sans", 18))
    
    # Topology Canvas Box
    cv_x1, cv_y1, cv_x2, cv_y2 = 60, 280, WIDTH - 60, 1180
    draw.rounded_rectangle([cv_x1, cv_y1, cv_x2, cv_y2], radius=28, fill=CARD_BG, outline=CARD_BORDER, width=2)
    
    # Legend Overlay
    draw.ellipse([85, 305, 97, 317], fill=LAVENDER)
    draw.text((105, 302), "Local Device", fill=TEXT_MUTED, font=get_font("sans", 15, bold=True))
    draw.ellipse([230, 305, 242, 317], fill=MINT)
    draw.text((250, 302), "Direct Peer (1 Hop)", fill=TEXT_MUTED, font=get_font("sans", 15, bold=True))
    draw.ellipse([420, 305, 432, 317], fill=ACCENT_BLUE)
    draw.text((440, 302), "Multi-Hop (2+ Hops)", fill=TEXT_MUTED, font=get_font("sans", 15, bold=True))
    
    # Node Coordinates
    center_a = (500, 720)   # Alpha (Local Device)
    node_b = (260, 520)     # Bravo Relay (Direct)
    node_c = (740, 520)     # Charlie Relay (Direct)
    node_d = (820, 880)     # Delta Rescue (Multi-Hop via Charlie)
    node_e = (180, 880)     # Echo Medic (Multi-Hop via Bravo)
    node_f = (500, 1040)    # Foxtrot Evac (Multi-Hop via Echo/Delta)
    
    # Draw Wireless Links (Dashed style)
    links = [
        (center_a, node_b, MINT, "1-Hop · -52dBm"),
        (center_a, node_c, MINT, "1-Hop · -61dBm"),
        (node_b, node_e, ACCENT_BLUE, "Hop 2"),
        (node_c, node_d, ACCENT_BLUE, "Hop 2"),
        (node_e, node_f, ACCENT_BLUE, "Hop 3"),
        (node_d, node_f, ACCENT_BLUE, "Hop 3")
    ]
    for p1, p2, col, label in links:
        draw.line([p1, p2], fill=col, width=3)
        # Link packet particles
        mx, my = (p1[0] + p2[0]) // 2, (p1[1] + p2[1]) // 2
        draw.ellipse([mx - 6, my - 6, mx + 6, my + 6], fill=(255, 255, 255))
        draw.ellipse([mx - 3, my - 3, mx + 3, my + 3], fill=MINT)
    
    # Concentric Pulse rings around Alpha Lead
    for r in [70, 95, 120]:
        draw.ellipse([center_a[0]-r, center_a[1]-r, center_a[0]+r, center_a[1]+r], outline=(60, 50, 85), width=2)
    
    # Draw Nodes
    nodes = [
        (center_a, "Alpha-Lead\n(You)", LAVENDER, ON_LAVENDER, 55, "HQ Command"),
        (node_b, "Bravo-Relay", MINT, ON_MINT, 45, "Direct (1 Hop)"),
        (node_c, "Charlie-Relay", MINT, ON_MINT, 45, "Direct (1 Hop)"),
        (node_d, "Delta-Rescue", ACCENT_BLUE, (15, 30, 50), 45, "2 Hops via C"),
        (node_e, "Echo-Medic", ACCENT_BLUE, (15, 30, 50), 45, "2 Hops via B"),
        (node_f, "Foxtrot-Evac", ACCENT_BLUE, (15, 30, 50), 45, "3 Hops via E/D"),
    ]
    for pt, name, col, text_col, radius, desc in nodes:
        draw.ellipse([pt[0]-radius, pt[1]-radius, pt[0]+radius, pt[1]+radius], fill=col, outline=(255, 255, 255), width=2)
        draw.text((pt[0] - 30, pt[1] - 12), name.split()[0], fill=text_col, font=get_font("sans", 16, bold=True))
        # Label below node
        draw.text((pt[0] - 45, pt[1] + radius + 8), desc, fill=TEXT_MUTED, font=get_font("sans", 14, bold=True))
    
    # Selected Node Inspection Card
    draw.rounded_rectangle([60, 1210, WIDTH - 60, 1420], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((90, 1235), "Selected Node Details: Delta-Rescue", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    draw.text((90, 1270), "Route Path: Alpha-Lead → Charlie-Relay → Delta-Rescue (2 Hops)", fill=LAVENDER, font=get_font("sans", 17, bold=True))
    draw.text((90, 1305), "Transport: Google Nearby Connections (P2P_CLUSTER) · BLE + Wi-Fi Aware", fill=TEXT_MUTED, font=get_font("sans", 16))
    draw.text((90, 1340), "Battery: 82% · Signal Strength: -64 dBm · Last Ping: 400ms ago", fill=MINT, font=get_font("sans", 16, bold=True))
    
    # Action Pill Buttons below
    draw.rounded_rectangle([60, 1450, WIDTH//2 - 15, 1530], radius=26, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((140, 1475), "Inspect Packet Route", fill=TEXT_WHITE, font=get_font("sans", 18, bold=True))
    
    draw.rounded_rectangle([WIDTH//2 + 15, 1450, WIDTH - 60, 1530], radius=26, fill=MINT)
    draw.text((WIDTH//2 + 95, 1475), "Open Direct Chat", fill=ON_MINT, font=get_font("sans", 18, bold=True))
    
    draw_bottom_dock(draw, active_tab="topology")
    img.save(os.path.join(OUTPUT_DIR, "02_network_topology.png"))

# -------------------------------------------------------------
# SCREEN 3: EMERGENCY SOS BROADCAST
# -------------------------------------------------------------
def render_emergency_sos():
    img, draw = create_base_phone()
    
    # Top Bar
    draw.rounded_rectangle([60, 95, 130, 145], radius=25, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((85, 108), "←", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    draw.text((150, 108), "Emergency SOS Broadcast", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    
    draw.text((60, 175), "High-Priority Alert Trigger", fill=TEXT_WHITE, font=get_font("serif", 40, bold=True))
    draw.text((60, 230), "Transmits urgent distress beacons across all nodes in the mesh", fill=TEXT_MUTED, font=get_font("sans", 18))
    
    # Giant Center Pulsing SOS Button
    cx, cy = WIDTH // 2, 450
    # Pulse rings
    for r in [170, 140, 115]:
        draw.ellipse([cx-r, cy-r, cx+r, cy+r], fill=(55, 20, 24, 80))
    draw.ellipse([cx-95, cy-95, cx+95, cy+95], fill=EMERGENCY_RED, outline=(255, 255, 255), width=5)
    draw.text((cx - 52, cy - 38), "SOS", fill=(255, 255, 255), font=get_font("sans", 46, bold=True))
    draw.text((cx - 58, cy + 20), "TAP TO TRIGGER", fill=(255, 255, 255), font=get_font("sans", 14, bold=True))
    
    # Categories Header
    draw.text((60, 620), "Select Emergency Category", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    
    categories = [
        ("Medical Emergency", "Code: MEDICAL_CRITICAL · Severe injuries / triage", True),
        ("Search & Rescue / Accident", "Code: ACCIDENT_RESCUE · Entrapped victims", False),
        ("Fire / Hazard Outbreak", "Code: FIRE_HAZARD · Structural danger / gas leak", False),
        ("General Emergency Distress", "Code: GENERAL_EMERGENCY · Immediate assistance", False),
    ]
    
    y = 665
    for title, desc, selected in categories:
        bg = EMERGENCY_BG if selected else CARD_BG
        border = EMERGENCY_RED if selected else CARD_BORDER
        draw.rounded_rectangle([60, y, WIDTH - 60, y + 100], radius=22, fill=bg, outline=border, width=2 if selected else 1)
        
        # Indicator circle
        draw.ellipse([85, y + 33, 115, y + 63], fill=EMERGENCY_RED if selected else CARD_BORDER)
        if selected:
            draw.ellipse([93, y + 41, 107, y + 55], fill=(255, 255, 255))
            
        draw.text((135, y + 22), title, fill=TEXT_WHITE, font=get_font("sans", 20, bold=True))
        draw.text((135, y + 55), desc, fill=TEXT_MUTED if not selected else EMERGENCY_RED, font=get_font("sans", 16))
        y += 115
        
    # Emergency Situation Note Box
    draw.text((60, 1145), "Emergency Incident Note", fill=TEXT_WHITE, font=get_font("sans", 20, bold=True))
    draw.rounded_rectangle([60, 1185, WIDTH - 60, 1315], radius=20, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((85, 1215), "2 victims injured at building 4 collapse. Need stretcher and", fill=TEXT_WHITE, font=get_font("sans", 18))
    draw.text((85, 1250), "oxygen tank urgently at Sector 7 perimeter.", fill=TEXT_WHITE, font=get_font("sans", 18))
    
    # Broadcast Action Button
    draw.rounded_rectangle([60, 1360, WIDTH - 60, 1450], radius=32, fill=EMERGENCY_RED)
    draw.text((WIDTH // 2 - 180, 1390), "✦ BROADCAST MEDICAL SOS", fill=(255, 255, 255), font=get_font("sans", 22, bold=True))
    
    # Double-Confirmation Safety Notice Pill
    draw.rounded_rectangle([140, 1480, WIDTH - 140, 1530], radius=25, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((170, 1495), "⚠️ Alert will sound siren alarms on all 4 connected mesh nodes", fill=TEXT_MUTED, font=get_font("sans", 15))
    
    draw_bottom_dock(draw, active_tab="sos")
    img.save(os.path.join(OUTPUT_DIR, "03_emergency_sos.png"))

# -------------------------------------------------------------
# SCREEN 4: MULTI-HOP CHAT & ROUTING
# -------------------------------------------------------------
def render_multihop_chat():
    img, draw = create_base_phone()
    
    # Chat Header
    draw.rounded_rectangle([60, 95, 130, 145], radius=25, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((85, 108), "←", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    
    draw.text((150, 100), "Delta-Rescue (Search Team)", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    draw.ellipse([150, 133, 160, 143], fill=MINT)
    draw.text((170, 128), "Multi-Hop Route  ·  3 Hops  ·  Battery 82%", fill=MINT, font=get_font("sans", 15, bold=True))
    
    draw.rounded_rectangle([WIDTH - 150, 95, WIDTH - 60, 145], radius=25, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((WIDTH - 130, 108), "node-d", fill=TEXT_MUTED, font=get_font("sans", 16, bold=True))
    
    # Route Hop Trail Pill
    draw.rounded_rectangle([60, 165, WIDTH - 60, 220], radius=22, fill=(24, 28, 36), outline=CARD_BORDER, width=1)
    draw.text((85, 182), "Hop Chain:  Alpha (You)  →  Bravo (R1)  →  Charlie (R2)  →  Delta", fill=LAVENDER, font=get_font("sans", 16, bold=True))
    
    # Message Bubbles
    messages = [
        ("incoming", "Delta-Rescue", "Sector 4 reconnaissance complete. Access road blocked by landslide debris.", "11:24 AM", "3 Hops"),
        ("outgoing", "Alpha-Lead (You)", "Acknowledged Delta. Route medical supplies and crew via Charlie relay.", "11:26 AM", "DELIVERED"),
        ("incoming", "Delta-Rescue", "Received! Multi-hop route verified via Bravo and Charlie. Radio link stable.", "11:28 AM", "3 Hops"),
        ("outgoing", "Alpha-Lead (You)", "Hold current position. Evacuation team Bravo is departing now.", "11:30 AM", "DELIVERED"),
        ("outgoing", "Alpha-Lead (You)", "Transmitting updated GPS grid coordinates for landing pad Bravo.", "11:31 AM", "IN_FLIGHT"),
    ]
    
    y = 250
    for sender_type, sender_name, text, time_str, status in messages:
        if sender_type == "incoming":
            # Left-aligned dark card
            x1 = 60
            x2 = WIDTH - 260
            draw.rounded_rectangle([x1, y, x2, y + 130], radius=22, fill=CARD_BG, outline=CARD_BORDER, width=1)
            draw.text((x1 + 25, y + 18), sender_name, fill=LAVENDER, font=get_font("sans", 16, bold=True))
            draw.text((x1 + 25, y + 48), text, fill=TEXT_WHITE, font=get_font("sans", 18))
            draw.text((x1 + 25, y + 95), f"{time_str}  ·  via {status}", fill=TEXT_SUBTLE, font=get_font("sans", 14))
        else:
            # Right-aligned Lavender card
            x1 = 260
            x2 = WIDTH - 60
            draw.rounded_rectangle([x1, y, x2, y + 130], radius=22, fill=LAVENDER if status != "IN_FLIGHT" else (50, 42, 68))
            text_color = ON_LAVENDER if status != "IN_FLIGHT" else TEXT_WHITE
            draw.text((x1 + 25, y + 18), sender_name, fill=text_color, font=get_font("sans", 16, bold=True))
            draw.text((x1 + 25, y + 48), text, fill=text_color, font=get_font("sans", 18))
            
            check_str = "✓✓ DELIVERED" if status == "DELIVERED" else "⏳ IN_FLIGHT (Hop 2)"
            draw.text((x2 - 190, y + 95), f"{time_str}  ·  {check_str}", fill=text_color, font=get_font("sans", 14, bold=True))
            
        y += 150
        
    # Quick Response Chips
    chips = ["Confirm Route?", "Medic En Route", "Hold Position", "All Clear"]
    chip_x = 60
    for chip in chips:
        draw.rounded_rectangle([chip_x, y + 10, chip_x + 200, y + 60], radius=20, fill=CARD_BG, outline=CARD_BORDER, width=1)
        draw.text((chip_x + 25, y + 24), chip, fill=MINT, font=get_font("sans", 16, bold=True))
        chip_x += 220
        
    # Bottom Input Bar
    draw.rounded_rectangle([60, HEIGHT - 180, WIDTH - 180, HEIGHT - 100], radius=26, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((95, HEIGHT - 148), "Emergency or chat message...", fill=TEXT_SUBTLE, font=get_font("sans", 18))
    
    # Send Button
    draw.ellipse([WIDTH - 160, HEIGHT - 180, WIDTH - 80, HEIGHT - 100], fill=LAVENDER)
    draw.text((WIDTH - 130, HEIGHT - 150), "➤", fill=ON_LAVENDER, font=get_font("sans", 24, bold=True))
    
    img.save(os.path.join(OUTPUT_DIR, "04_multi_hop_chat.png"))

# -------------------------------------------------------------
# SCREEN 5: MESSAGE ROUTING DETAILS (PACKET INSPECTOR)
# -------------------------------------------------------------
def render_routing_details():
    img, draw = create_base_phone()
    
    # Header
    draw.rounded_rectangle([60, 95, 130, 145], radius=25, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((85, 108), "←", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    draw.text((150, 108), "Message Routing Inspector", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    
    draw.text((60, 175), "Hop-by-Hop Packet Trace", fill=TEXT_WHITE, font=get_font("serif", 40, bold=True))
    draw.text((60, 230), "Cryptographic packet verification and intermediate relay telemetry", fill=TEXT_MUTED, font=get_font("sans", 18))
    
    # Packet Overview Card
    draw.rounded_rectangle([60, 280, WIDTH - 60, 480], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((90, 310), "Packet UUID: 8f3c21a4-9e7b-4d01-a62c-35bc87e91d04", fill=TEXT_WHITE, font=get_font("sans", 18, bold=True))
    draw.rounded_rectangle([WIDTH - 210, 305, WIDTH - 90, 345], radius=15, fill=(26, 46, 14))
    draw.text((WIDTH - 195, 315), "DELIVERED", fill=MINT, font=get_font("sans", 14, bold=True))
    
    draw.text((90, 360), "Message Payload: 'Access road blocked by landslide. Need medevac.'", fill=LAVENDER, font=get_font("sans", 18))
    draw.text((90, 400), "Originator: Alpha-Lead  ·  Final Destination: Delta-Rescue", fill=TEXT_MUTED, font=get_font("sans", 16))
    draw.text((90, 435), "Total Latency: 320ms  ·  Total Hops: 3  ·  Initial TTL: 7  ·  Remaining TTL: 4", fill=MINT, font=get_font("sans", 16, bold=True))
    
    # Hop Sequence Timeline
    draw.text((60, 520), "Detailed Routing Sequence", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    
    hops = [
        ("Hop 0: Originator Node", "Alpha-Lead (Device A)", "Packet generated and committed to Room DB", "11:28:10 AM", "TTL: 7", LAVENDER),
        ("Hop 1: First Relay Forwarder", "Bravo-Relay (Device B)", "Received via Nearby Connections BLE. Decremented TTL", "11:28:11 AM", "TTL: 6", MINT),
        ("Hop 2: Intermediate Relay", "Charlie-Relay (Device C)", "Forwarded over Wi-Fi Aware. Route history updated", "11:28:12 AM", "TTL: 5", MINT),
        ("Hop 3: Destination Reached", "Delta-Rescue (Device D)", "Destination verified. Dispatched reverse DELIVERY_ACK", "11:28:13 AM", "TTL: 4", ACCENT_BLUE)
    ]
    
    y = 565
    for title, node_name, desc, time_str, ttl_str, color in hops:
        draw.line([(95, y), (95, y + 130)], fill=CARD_BORDER, width=3)
        draw.ellipse([80, y + 10, 110, y + 40], fill=color)
        
        draw.rounded_rectangle([135, y, WIDTH - 60, y + 115], radius=20, fill=CARD_BG, outline=CARD_BORDER, width=1)
        draw.text((160, y + 18), title, fill=color, font=get_font("sans", 16, bold=True))
        draw.text((160, y + 45), f"{node_name}  ·  {time_str}", fill=TEXT_WHITE, font=get_font("sans", 18, bold=True))
        draw.text((160, y + 78), desc, fill=TEXT_MUTED, font=get_font("sans", 15))
        
        # TTL Badge
        draw.rounded_rectangle([WIDTH - 180, y + 15, WIDTH - 90, y + 50], radius=12, fill=(18, 22, 28))
        draw.text((WIDTH - 160, y + 22), ttl_str, fill=color, font=get_font("sans", 14, bold=True))
        y += 135
        
    # Reverse ACK Verification Card
    draw.rounded_rectangle([60, 1150, WIDTH - 60, 1310], radius=24, fill=(24, 34, 22), outline=MINT, width=1)
    draw.text((90, 1175), "✦ Reverse Delivery Acknowledgement (ACK)", fill=MINT, font=get_font("sans", 20, bold=True))
    draw.text((90, 1215), "ACK ID: ack-7729b1-e244  ·  Propagated D → C → B → A", fill=TEXT_WHITE, font=get_font("sans", 17))
    draw.text((90, 1250), "Originator message state flipped from IN_FLIGHT to DELIVERED with zero packet drops.", fill=TEXT_MUTED, font=get_font("sans", 16))
    
    draw_bottom_dock(draw, active_tab="topology")
    img.save(os.path.join(OUTPUT_DIR, "05_message_routing_trace.png"))

# -------------------------------------------------------------
# SCREEN 6: NETWORK ANALYTICS DASHBOARD
# -------------------------------------------------------------
def render_network_analytics():
    img, draw = create_base_phone()
    
    # Header
    draw.rounded_rectangle([60, 95, 130, 145], radius=25, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((85, 108), "←", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    draw.text((150, 108), "Network Analytics & Health", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    
    draw.text((60, 175), "Performance Engine", fill=TEXT_WHITE, font=get_font("serif", 40, bold=True))
    draw.text((60, 230), "Mathematical analysis calculated from Room SQLite transmission logs", fill=TEXT_MUTED, font=get_font("sans", 18))
    
    # Banner Card (Pastel Lilac)
    draw.rounded_rectangle([60, 280, WIDTH - 60, 390], radius=24, fill=LAVENDER)
    draw.text((90, 305), "✦ Dynamic Ad Hoc Mesh Efficiency", fill=ON_LAVENDER, font=get_font("sans", 17, bold=True))
    draw.text((90, 340), "98.4% packet delivery rate maintained across 6 physical test devices", fill=ON_LAVENDER, font=get_font("sans", 20, bold=True))
    
    # 2x2 Stat Tiles
    # Delivery Rate
    draw.rounded_rectangle([60, 420, WIDTH//2 - 15, 590], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.rounded_rectangle([85, 445, 175, 475], radius=12, fill=(26, 46, 14))
    draw.text((95, 450), "+1.8%", fill=MINT, font=get_font("sans", 15, bold=True))
    draw.text((85, 490), "Delivery Rate", fill=TEXT_MUTED, font=get_font("sans", 17))
    draw.text((85, 520), "98.4%", fill=TEXT_WHITE, font=get_font("serif", 36, bold=True))
    
    # Total Transmitted
    draw.rounded_rectangle([WIDTH//2 + 15, 420, WIDTH - 60, 590], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.rounded_rectangle([WIDTH//2 + 40, 445, WIDTH//2 + 180, 475], radius=12, fill=(26, 46, 14))
    draw.text((WIDTH//2 + 50, 450), "DELIVERED 244", fill=MINT, font=get_font("sans", 15, bold=True))
    draw.text((WIDTH//2 + 40, 490), "Total Transmitted", fill=TEXT_MUTED, font=get_font("sans", 17))
    draw.text((WIDTH//2 + 40, 520), "248 Pkts", fill=TEXT_WHITE, font=get_font("serif", 36, bold=True))
    
    # Avg Hops
    draw.rounded_rectangle([60, 610, WIDTH//2 - 15, 780], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.rounded_rectangle([85, 635, 170, 665], radius=12, fill=CARD_BORDER)
    draw.text((95, 640), "MAX 4", fill=LAVENDER, font=get_font("sans", 15, bold=True))
    draw.text((85, 680), "Average Hop Count", fill=TEXT_MUTED, font=get_font("sans", 17))
    draw.text((85, 710), "2.3 Hops", fill=TEXT_WHITE, font=get_font("serif", 36, bold=True))
    
    # Store & Forward
    draw.rounded_rectangle([WIDTH//2 + 15, 610, WIDTH - 60, 780], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.rounded_rectangle([WIDTH//2 + 40, 635, WIDTH//2 + 160, 665], radius=12, fill=(26, 46, 14))
    draw.text((WIDTH//2 + 50, 640), "QUEUE 0", fill=MINT, font=get_font("sans", 15, bold=True))
    draw.text((WIDTH//2 + 40, 680), "Forwarded for Peers", fill=TEXT_MUTED, font=get_font("sans", 17))
    draw.text((WIDTH//2 + 40, 710), "86 Msgs", fill=TEXT_WHITE, font=get_font("serif", 36, bold=True))
    
    # Uptime & Energy Card
    draw.rounded_rectangle([60, 810, WIDTH - 60, 990], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((90, 835), "Session Hardware Telemetry", fill=TEXT_WHITE, font=get_font("sans", 20, bold=True))
    
    draw.text((90, 880), "Mesh Session Uptime:  02:44:18  (Continuous Background Relay)", fill=LAVENDER, font=get_font("sans", 17, bold=True))
    draw.text((90, 915), "Local Battery Health: Good  ·  Current Charge: 88%  ·  Session Delta: -3%", fill=MINT, font=get_font("sans", 17))
    draw.text((90, 950), "Foreground Service: Running (WakeLock Active · ConnectedDevice Type)", fill=TEXT_MUTED, font=get_font("sans", 15))
    
    # Throughput Curve
    draw.rounded_rectangle([60, 1020, WIDTH - 60, 1260], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((90, 1045), "Packet Transmission Density Over Time", fill=TEXT_WHITE, font=get_font("sans", 18, bold=True))
    
    # Render wave
    chart_pts = [
        (90, 1200), (180, 1160), (270, 1180), (360, 1110), (450, 1140),
        (540, 1080), (630, 1130), (720, 1090), (810, 1120), (900, 1070)
    ]
    for i in range(len(chart_pts) - 1):
        draw.line([chart_pts[i], chart_pts[i+1]], fill=MINT, width=4)
        draw.polygon([chart_pts[i], chart_pts[i+1], (chart_pts[i+1][0], 1240), (chart_pts[i][0], 1240)], fill=(20, 32, 22))
        
    draw_bottom_dock(draw, active_tab="analytics")
    img.save(os.path.join(OUTPUT_DIR, "06_network_analytics.png"))

# -------------------------------------------------------------
# SCREEN 7: NEARBY PEER DISCOVERY
# -------------------------------------------------------------
def render_nearby_discovery():
    img, draw = create_base_phone()
    
    # Header
    draw.rounded_rectangle([60, 95, 130, 145], radius=25, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((85, 108), "←", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    draw.text((150, 108), "Nearby Peer Discovery", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    
    draw.text((60, 175), "Autonomous Radar", fill=TEXT_WHITE, font=get_font("serif", 40, bold=True))
    draw.text((60, 230), "Scanning for nearby advertising devices over Bluetooth LE & Wi-Fi Aware", fill=TEXT_MUTED, font=get_font("sans", 18))
    
    # Radar Animation Visualizer Box
    r_cx, r_cy = WIDTH // 2, 420
    draw.rounded_rectangle([60, 270, WIDTH - 60, 580], radius=26, fill=CARD_BG, outline=CARD_BORDER, width=1)
    
    for radius in [120, 85, 50]:
        draw.ellipse([r_cx - radius, r_cy - radius, r_cx + radius, r_cy + radius], outline=(45, 52, 65), width=2)
    draw.line([(r_cx - 130, r_cy), (r_cx + 130, r_cy)], fill=(45, 52, 65), width=2)
    draw.line([(r_cx, r_cy - 130), (r_cx, r_cy + 130)], fill=(45, 52, 65), width=2)
    
    # Radar Sweep Line
    draw.line([(r_cx, r_cy), (r_cx + 90, r_cy - 70)], fill=MINT, width=3)
    draw.ellipse([r_cx - 10, r_cy - 10, r_cx + 10, r_cy + 10], fill=LAVENDER)
    
    # Blips on Radar
    draw.ellipse([r_cx + 40, r_cy - 50, r_cx + 52, r_cy - 38], fill=MINT)
    draw.ellipse([r_cx - 65, r_cy + 30, r_cx - 53, r_cy + 42], fill=MINT)
    draw.ellipse([r_cx + 80, r_cy + 45, r_cx + 92, r_cy + 57], fill=LAVENDER)
    
    # Scanning Active Badge
    draw.rounded_rectangle([WIDTH//2 - 120, 520, WIDTH//2 + 120, 560], radius=20, fill=(26, 46, 14))
    draw.text((WIDTH//2 - 95, 530), "SCANNING ACTIVE  ✦", fill=MINT, font=get_font("sans", 15, bold=True))
    
    # Discovered Peer Devices List
    draw.text((60, 620), "Discovered Peers Within Range", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    
    peers = [
        ("Bravo-Relay (Relay 1)", "Signal: -54 dBm (Strong) · 88% Battery", "CONNECTED", MINT, True),
        ("Charlie-Relay (Relay 2)", "Signal: -68 dBm (Moderate) · 79% Battery", "CONNECTED", MINT, True),
        ("Echo-Medic (Dr. Vance)", "Signal: -79 dBm (Fair) · Ready to pair", "CONNECT", LAVENDER, False),
        ("Foxtrot-Evac (Field Unit)", "Signal: -88 dBm (Weak) · Discovered 20s ago", "CONNECT", LAVENDER, False),
    ]
    
    y = 665
    for name, info, action_label, action_color, is_conn in peers:
        draw.rounded_rectangle([60, y, WIDTH - 60, y + 105], radius=22, fill=CARD_BG, outline=CARD_BORDER, width=1)
        draw.ellipse([85, y + 35, 115, y + 65], fill=action_color if is_conn else CARD_BORDER)
        if is_conn:
            draw.ellipse([95, y + 45, 105, y + 55], fill=(255, 255, 255))
            
        draw.text((135, y + 25), name, fill=TEXT_WHITE, font=get_font("sans", 20, bold=True))
        draw.text((135, y + 58), info, fill=TEXT_MUTED, font=get_font("sans", 16))
        
        # Action Button Pill
        draw.rounded_rectangle([WIDTH - 210, y + 30, WIDTH - 90, y + 75], radius=20, fill=action_color)
        draw.text((WIDTH - 185, y + 42), action_label, fill=ON_MINT if is_conn else ON_LAVENDER, font=get_font("sans", 15, bold=True))
        y += 120
        
    draw_bottom_dock(draw, active_tab="radar")
    img.save(os.path.join(OUTPUT_DIR, "07_nearby_discovery.png"))

# -------------------------------------------------------------
# SCREEN 8: CONNECTION & TRANSPORT MANAGER
# -------------------------------------------------------------
def render_connection_manager():
    img, draw = create_base_phone()
    
    # Header
    draw.rounded_rectangle([60, 95, 130, 145], radius=25, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((85, 108), "←", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    draw.text((150, 108), "Transport & Link Manager", fill=TEXT_WHITE, font=get_font("sans", 22, bold=True))
    
    draw.text((60, 175), "Wireless Interfaces", fill=TEXT_WHITE, font=get_font("serif", 40, bold=True))
    draw.text((60, 230), "Select primary communication layer and manage hardware socket pools", fill=TEXT_MUTED, font=get_font("sans", 18))
    
    # Transport Mode Selector
    draw.text((60, 280), "Select Transport Protocol", fill=TEXT_WHITE, font=get_font("sans", 20, bold=True))
    
    # Option 1: Nearby Connections
    draw.rounded_rectangle([60, 320, WIDTH - 60, 440], radius=24, fill=(26, 34, 24), outline=MINT, width=2)
    draw.text((90, 345), "Google Nearby Connections (P2P_CLUSTER)", fill=MINT, font=get_font("sans", 20, bold=True))
    draw.text((90, 380), "High-speed multi-peer mesh using Bluetooth LE and Wi-Fi Direct. Optimal for multi-hop.", fill=TEXT_WHITE, font=get_font("sans", 16))
    draw.rounded_rectangle([WIDTH - 180, 345, WIDTH - 90, 380], radius=15, fill=MINT)
    draw.text((WIDTH - 165, 353), "ACTIVE", fill=ON_MINT, font=get_font("sans", 14, bold=True))
    
    # Option 2: Wi-Fi Direct
    draw.rounded_rectangle([60, 460, WIDTH - 60, 580], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((90, 485), "Wi-Fi Direct Raw Sockets (P2P Group)", fill=TEXT_WHITE, font=get_font("sans", 20, bold=True))
    draw.text((90, 520), "Direct TCP ServerSocket architecture (Port 8888) with Autonomous Group Owner.", fill=TEXT_MUTED, font=get_font("sans", 16))
    draw.rounded_rectangle([WIDTH - 180, 485, WIDTH - 90, 520], radius=15, fill=CARD_BORDER)
    draw.text((WIDTH - 165, 493), "SELECT", fill=TEXT_MUTED, font=get_font("sans", 14, bold=True))
    
    # Active Sockets
    draw.text((60, 620), "Active Physical Sockets (2 Connected)", fill=TEXT_WHITE, font=get_font("sans", 20, bold=True))
    
    sockets = [
        ("Bravo-Relay · Socket #1", "Nearby Endpoint: 4F9A · Latency: 38ms · Packets: 184", "DISCONNECT"),
        ("Charlie-Relay · Socket #2", "Nearby Endpoint: 8C1D · Latency: 44ms · Packets: 142", "DISCONNECT")
    ]
    y = 665
    for sock_title, sock_info, action in sockets:
        draw.rounded_rectangle([60, y, WIDTH - 60, y + 105], radius=22, fill=CARD_BG, outline=CARD_BORDER, width=1)
        draw.ellipse([85, y + 38, 115, y + 68], fill=MINT)
        draw.text((135, y + 25), sock_title, fill=TEXT_WHITE, font=get_font("sans", 20, bold=True))
        draw.text((135, y + 58), sock_info, fill=TEXT_MUTED, font=get_font("sans", 16))
        
        draw.rounded_rectangle([WIDTH - 210, y + 32, WIDTH - 90, y + 72], radius=18, fill=CARD_BORDER)
        draw.text((WIDTH - 190, y + 42), action, fill=EMERGENCY_RED, font=get_font("sans", 14, bold=True))
        y += 120
        
    # Manual Socket IP Connect Card
    draw.text((60, 930), "Direct IP Socket Connect (Wi-Fi Direct)", fill=TEXT_WHITE, font=get_font("sans", 20, bold=True))
    draw.rounded_rectangle([60, 970, WIDTH - 60, 1100], radius=24, fill=CARD_BG, outline=CARD_BORDER, width=1)
    draw.text((90, 1000), "Peer IP Address: 192.168.49.1  ·  Port: 8888", fill=LAVENDER, font=get_font("sans", 18, bold=True))
    draw.text((90, 1040), "Direct TCP link for non-Nearby devices over raw 802.11 Wi-Fi frames.", fill=TEXT_MUTED, font=get_font("sans", 16))
    
    draw_bottom_dock(draw, active_tab="home")
    img.save(os.path.join(OUTPUT_DIR, "08_connection_manager.png"))

if __name__ == "__main__":
    print("Generating RescueMesh UI Screenshots...")
    render_home_dashboard()
    print("1/8: Home Dashboard generated.")
    render_network_topology()
    print("2/8: Network Topology Visualizer generated.")
    render_emergency_sos()
    print("3/8: Emergency SOS Screen generated.")
    render_multihop_chat()
    print("4/8: Multi-Hop Chat Screen generated.")
    render_routing_details()
    print("5/8: Message Routing Details generated.")
    render_network_analytics()
    print("6/8: Network Analytics generated.")
    render_nearby_discovery()
    print("7/8: Nearby Peer Discovery generated.")
    render_connection_manager()
    print("8/8: Connection & Transport Manager generated.")
    print("All UI images successfully generated in:", OUTPUT_DIR)
