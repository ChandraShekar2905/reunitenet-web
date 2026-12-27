import 'leaflet/dist/leaflet.css'
import { useEffect, useMemo, useRef, useState } from 'react'
import { CircleMarker, MapContainer, Popup, TileLayer } from 'react-leaflet'
import type { CircleMarker as LeafletMarker, LatLngBoundsExpression, Map as LeafletMap } from 'leaflet'
import { ApiError, api } from '../api/client'
import type { FacilityView } from '../api/types'
import { LoadingRows } from '../components/LoadingRows'
import { PageHeader } from '../components/PageHeader'
import { usePageTitle } from '../components/usePageTitle'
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

const FACILITY_ZOOM = 10      // close enough to tell facilities in one city apart

/** Registered survivors as a share of the facility's capacity, or null when the capacity is unknown. */
const fullness = (f: FacilityView) => f.capacity ? f.survivors / f.capacity : null

/** "2%", but "<1%" rather than a "0%" that would read as empty. */
const percent = (share: number) => share > 0 && share < 0.01 ? '<1%' : `${Math.round(share * 100)}%`

/** Every facility on a US map, sized by how many survivors are registered there. */
export function MapPage() {
  usePageTitle('Map')
  const [facilities, setFacilities] = useState<FacilityView[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [selected, setSelected] = useState<string | null>(null)
  // Leaflet moves the map and opens popups through its own objects, outside React, so keep hold of them.
  const map = useRef<LeafletMap>(null)
  const frame = useRef<HTMLDivElement>(null)
  const markers = useRef(new Map<string, LeafletMarker>())
  const onArrival = useRef<() => void>(() => {})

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

  /** Drops a popup still waiting for its flight to end. Only our own listener: Leaflet's redraw the pins and tiles. */
  const forgetArrival = () => map.current?.off('moveend', onArrival.current)

  /** From the table: bring the map into view, move to the facility, then open its popup. */
  const showOnMap = (f: FacilityView) => {
    const still = matchMedia('(prefers-reduced-motion: reduce)').matches
    setSelected(f.facilityId)
    frame.current?.scrollIntoView({ block: 'center', behavior: still ? 'auto' : 'smooth' })
    map.current?.closePopup()
    forgetArrival()
    onArrival.current = () => markers.current.get(f.facilityId)?.openPopup()
    map.current?.once('moveend', onArrival.current)
    map.current?.flyTo([f.latitude!, f.longitude!], FACILITY_ZOOM, { animate: !still, duration: 0.8 })
  }
  const showAll = () => {
    setSelected(null)
    forgetArrival()
    map.current?.closePopup().fitBounds(USA)
  }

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
        <p className="caption muted">Larger pins hold more survivors; hollow pins hold none.</p>
        <div className="map-frame" ref={frame}>
          <MapContainer ref={map} bounds={USA} scrollWheelZoom={false} aria-label="Map of facilities">
            <TileLayer url={TILES} attribution={ATTRIBUTION} subdomains="abcd" />
            {located.map(f => {
              const type = typeOf(f)
              const color = colors[f.type && TYPES[f.type] ? f.type : 'OTHER']
              return (
                <CircleMarker key={f.facilityId}
                              ref={m => { if (m) markers.current.set(f.facilityId, m); else markers.current.delete(f.facilityId) }}
                              center={[f.latitude!, f.longitude!]} radius={radius(f.survivors)}
                              pathOptions={{ color, fillColor: color, fillOpacity: f.survivors > 0 ? 0.55 : 0, weight: 1.5 }}>
                  <Popup>
                    <strong>{f.name}</strong><br />
                    {type.label} · {f.city}, {f.state}<br />
                    <span style={{ fontFamily: 'var(--font-mono)' }}>
                      {f.survivors}{f.capacity ? ` / ${f.capacity.toLocaleString()}` : ''} SURVIVORS
                    </span>
                    {fullness(f) !== null && <> · {percent(fullness(f)!)} full</>}
                  </Popup>
                </CircleMarker>
              )
            })}
          </MapContainer>
          <div className="legend" role="group" aria-label="Legend">
            {[...Object.values(TYPES), OTHER].map(t => (
              <span key={t.label} className="legend-item" style={{ '--dot': t.color } as React.CSSProperties}>{t.label}</span>
            ))}
          </div>
          {selected && <button type="button" className="btn btn-small map-reset" onClick={showAll}>Show all facilities</button>}
        </div>
      </section>

      {!facilities && !error && <LoadingRows label="Loading facilities" />}

      {/* The same data as a table: readable without the map, and by screen readers */}
      {facilities && (
        <section>
          <div className="section-head"><h2 className="heading-sm">Facilities</h2></div>
          <table className="table stacked">
            <thead><tr><th>Facility</th><th>Type</th><th>Location</th><th>Region</th><th className="right">Survivors</th><th className="right">Capacity</th><th className="full">Full</th></tr></thead>
            <tbody>
              {[...facilities].sort((a, b) => b.survivors - a.survivors).map(f => (
                <tr key={f.facilityId} className={f.facilityId === selected ? 'selected' : undefined}>
                  <td className="body-sm main">
                    {f.latitude !== null && f.longitude !== null
                      ? <button type="button" className="link-button" title="Show on the map" onClick={() => showOnMap(f)}>{f.name}</button>
                      : f.name}
                  </td>
                  <td className="side"><span className="legend-item" style={{ '--dot': typeOf(f).color } as React.CSSProperties}>{typeOf(f).label}</span></td>
                  <td className="body-sm">{f.city}, {f.state}</td>
                  <td className="body-sm">{f.regionName}</td>
                  <td className="num right" data-label="Survivors">{f.survivors}</td>
                  <td className="num right" data-label="Capacity">{f.capacity?.toLocaleString() ?? '—'}</td>
                  <td className="full" data-label="Full"><Fullness share={fullness(f)} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}
    </div>
  )
}

function Fullness({ share }: { share: number | null }) {
  if (share === null) return <span className="muted">—</span>
  return (
    <span className="score">
      <span className="bar" aria-hidden="true"><span style={{ width: `${Math.min(share, 1) * 100}%` }} /></span>
      <span className="num">{percent(share)}</span>
    </span>
  )
}
