import 'leaflet/dist/leaflet.css'
import { useEffect, useMemo, useState } from 'react'
import { CircleMarker, MapContainer, Popup, TileLayer } from 'react-leaflet'
import type { LatLngBoundsExpression } from 'leaflet'
import { ApiError, api } from '../api/client'
import type { FacilityView } from '../api/types'
import { LoadingRows } from '../components/LoadingRows'
import { PageHeader } from '../components/PageHeader'
import { plural } from '../format'

// Light, label-quiet basemap that sits well on the ivory canvas. Attribution is required by both providers.
// CARTO needs a free key on every tile request (carto.com/basemaps/apikey). It ends up in the public bundle, which is
// normal for map keys: it is restricted to this site's domain on CARTO's side. Without it, tiles show a watermark.
const CARTO_KEY = import.meta.env.VITE_CARTO_API_KEY as string | undefined
const TILES = 'https://{s}.basemaps.cartocdn.com/rastertiles/light_all/{z}/{x}/{y}{r}.png' // {r} = @2x on Retina screens
  + (CARTO_KEY ? `?key=${encodeURIComponent(CARTO_KEY)}` : '')
const ATTRIBUTION = '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors &copy; <a href="https://carto.com/attributions">CARTO</a>'
const USA: LatLngBoundsExpression = [[24, -125], [49.5, -66]]

/** Facility types → pin colour variable and label. Colour is never the only cue: the legend and popup name the type. */
const TYPES: Record<string, { label: string; color: string }> = {
  SHELTER: { label: 'Shelter', color: 'var(--pin-shelter)' },
  HOSPITAL: { label: 'Hospital', color: 'var(--pin-hospital)' },
  RELIEF_CAMP: { label: 'Relief camp', color: 'var(--pin-camp)' },
}
const OTHER = { label: 'Other', color: 'var(--pin-other)' }
const typeOf = (f: FacilityView) => TYPES[f.type ?? ''] ?? OTHER

/** Leaflet draws SVG with real colours, so read the CSS variables once. */
function cssColor(variable: string): string {
  const name = variable.slice(4, -1)
  return getComputedStyle(document.documentElement).getPropertyValue(name).trim() || '#8a8a84'
}

/** Pin area grows with the number of survivors (radius ∝ √n), so big shelters don't swamp the map. */
const radius = (n: number) => 6 + Math.sqrt(n) * 3

/** Every facility on a US map, sized by how many survivors are registered there. */
export function MapPage() {
  const [facilities, setFacilities] = useState<FacilityView[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api<FacilityView[]>('/api/facilities')
      .then(setFacilities)
      .catch((e: unknown) => setError(e instanceof ApiError ? e.message : 'Could not load facilities.'))
  }, [])

  const colors = useMemo(() => Object.fromEntries(
    [...Object.entries(TYPES), ['OTHER', OTHER] as const].map(([k, t]) => [k, cssColor(t.color)])), [])
  const total = facilities?.reduce((n, f) => n + f.survivors, 0) ?? 0
  const occupied = facilities?.filter(f => f.survivors > 0).length ?? 0
  // Biggest first: later pins are drawn on top, so a small one is never hidden under a big one.
  const located = (facilities?.filter(f => f.latitude !== null && f.longitude !== null) ?? [])
    .sort((a, b) => b.survivors - a.survivors)

  return (
    <div className="container page-body">
      <PageHeader title="Where survivors are">
        <p className="page-lead">
          {facilities ? `${plural(total, 'survivor')} registered at ${occupied} of ${plural(facilities.length, 'facility', 'facilities')}.`
            : 'Shelters, hospitals and relief camps across the country.'}
        </p>
      </PageHeader>

      {error && <p className="notice notice-error" role="alert">{error}</p>}

      <section className="stack">
        <div className="legend" aria-label="Legend">
          {[...Object.values(TYPES), OTHER].map(t => (
            <span key={t.label} className="legend-item" style={{ '--dot': t.color } as React.CSSProperties}>{t.label}</span>
          ))}
          <span className="caption muted">Larger pins hold more survivors; hollow pins hold none.</span>
        </div>
        <div className="map-frame">
          <MapContainer bounds={USA} scrollWheelZoom={false} aria-label="Map of facilities">
            <TileLayer url={TILES} attribution={ATTRIBUTION} subdomains="abcd" />
            {located.map(f => {
              const type = typeOf(f)
              const color = colors[f.type && TYPES[f.type] ? f.type : 'OTHER']
              return (
                <CircleMarker key={f.facilityId} center={[f.latitude!, f.longitude!]} radius={radius(f.survivors)}
                              pathOptions={{ color, fillColor: color, fillOpacity: f.survivors > 0 ? 0.55 : 0, weight: 1.5 }}>
                  <Popup>
                    <strong>{f.name}</strong><br />
                    {type.label} · {f.city}, {f.state}<br />
                    <span style={{ fontFamily: 'var(--font-mono)' }}>
                      {f.survivors}{f.capacity ? ` / ${f.capacity.toLocaleString()}` : ''} SURVIVORS
                    </span>
                  </Popup>
                </CircleMarker>
              )
            })}
          </MapContainer>
        </div>
      </section>

      {!facilities && !error && <LoadingRows label="Loading facilities" />}

      {/* The same data as a table: readable without the map, and by screen readers */}
      {facilities && (
        <section>
          <div className="section-head"><h2 className="heading-sm">Facilities</h2></div>
          <table className="table stacked">
            <thead><tr><th>Facility</th><th>Type</th><th>Location</th><th>Region</th><th className="right">Survivors</th><th className="right">Capacity</th></tr></thead>
            <tbody>
              {[...facilities].sort((a, b) => b.survivors - a.survivors).map(f => (
                <tr key={f.facilityId}>
                  <td className="body-sm main">{f.name}</td>
                  <td className="side"><span className="legend-item" style={{ '--dot': typeOf(f).color } as React.CSSProperties}>{typeOf(f).label}</span></td>
                  <td className="body-sm">{f.city}, {f.state}</td>
                  <td className="body-sm">{f.regionName}</td>
                  <td className="num right" data-label="Survivors">{f.survivors}</td>
                  <td className="num right" data-label="Capacity">{f.capacity?.toLocaleString() ?? '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}
    </div>
  )
}
