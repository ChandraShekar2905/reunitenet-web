-- Reference data: the place hierarchy and incidents from legacy sample-data/config.
-- Region coordinates are the centre (average) of their facilities, as in the legacy app.

INSERT INTO region (region_id, name, state, latitude, longitude) VALUES
    ('TX-GULF', 'Texas Gulf Coast', 'TX', 29.587, -95.1857),
    ('LA-SE', 'Southeast Louisiana', 'LA', 30.201, -90.629),
    ('CA-NORTH', 'Northern California', 'CA', 38.581, -121.494),
    ('IL-CHI', 'Chicago Metro', 'IL', 41.878, -87.629),
    ('PNW', 'Pacific Northwest', 'OR/WA', 46.5605, -122.5055);

INSERT INTO facility (facility_id, region_id, name, type, city, state, latitude, longitude, capacity) VALUES
    ('HOU-BCC', 'TX-GULF', 'Bayou City Convention Center Shelter', 'SHELTER', 'Houston', 'TX', 29.752, -95.358, 2500),
    ('HOU-SMH', 'TX-GULF', 'St. Mary''s General Hospital', 'HOSPITAL', 'Houston', 'TX', 29.708, -95.401, 600),
    ('GLV-ICS', 'TX-GULF', 'Galveston Island Community Shelter', 'SHELTER', 'Galveston', 'TX', 29.301, -94.798, 400),
    ('BTR-RCC', 'LA-SE', 'Red Cross Relief Camp - Baton Rouge', 'RELIEF_CAMP', 'Baton Rouge', 'LA', 30.451, -91.187, 800),
    ('NOL-CMC', 'LA-SE', 'Crescent City Medical Center', 'HOSPITAL', 'New Orleans', 'LA', 29.951, -90.071, 450),
    ('SAC-CFS', 'CA-NORTH', 'Capitol Fairgrounds Shelter', 'SHELTER', 'Sacramento', 'CA', 38.581, -121.494, 1200),
    ('CHI-LGH', 'IL-CHI', 'Lakeshore General Hospital', 'HOSPITAL', 'Chicago', 'IL', 41.878, -87.629, 700),
    ('SEA-PSR', 'PNW', 'Puget Sound Relief Camp', 'RELIEF_CAMP', 'Seattle', 'WA', 47.606, -122.332, 900),
    ('PDX-CEC', 'PNW', 'Portland Coastal Evacuation Center', 'SHELTER', 'Portland', 'OR', 45.515, -122.679, 1000);

INSERT INTO incident (incident_id, name, type, category, date) VALUES
    ('HURR-DELTA', 'Hurricane Delta', 'NATURAL', 'Hurricane', DATE '2026-11-10'),
    ('HCP-EXPL', 'Harbor Chemical Plant Explosion', 'HUMAN_CAUSED', 'Industrial accident', DATE '2026-11-11'),
    ('SAC-FLOOD', 'Sacramento River Flood', 'NATURAL', 'Flood', DATE '2026-11-08'),
    ('CHI-ATTACK', 'Union Station Attack', 'HUMAN_CAUSED', 'Terrorist attack', DATE '2026-11-12'),
    ('CASCADIA', 'Cascadia Earthquake and Tsunami', 'NATURAL', 'Earthquake and tsunami', DATE '2026-11-09');
