// Reusable Leaflet + OpenStreetMap component for BorrowBox.
window.borrowBoxMap = (function () {
  let map = null;
  let marker = null;
  let circle = null;
  let changeCallback = null;

  // Default demo location: Hyderabad, India.
  const DEFAULT_LOCATION = {
    latitude: 17.3850,
    longitude: 78.4867
  };

  let selectedLocation = { ...DEFAULT_LOCATION };

  function isValidCoords(lat, lng) {
    const la = Number(lat);
    const ln = Number(lng);
    return Number.isFinite(la) && Number.isFinite(ln) && la >= -90 && la <= 90 && ln >= -180 && ln <= 180;
  }

  function init(containerId = 'location-map', options = {}) {
    const container = document.getElementById(containerId);
    if (!container) {
      console.error('BorrowBox map container not found:', containerId);
      return null;
    }
    if (!window.L) {
      console.error('Leaflet library is not loaded.');
      return null;
    }

    if (options.onChange && typeof options.onChange === 'function') {
      changeCallback = options.onChange;
    }

    const startLat = isValidCoords(options.latitude, options.longitude)
      ? Number(options.latitude)
      : selectedLocation.latitude;
    const startLng = isValidCoords(options.latitude, options.longitude)
      ? Number(options.longitude)
      : selectedLocation.longitude;

    selectedLocation = { latitude: startLat, longitude: startLng };

    if (map) {
      map.invalidateSize();
      setLocation(startLat, startLng, options.zoom || 13);
      return map;
    }

    const readonly = Boolean(options.readonly);
    const approximate = Boolean(options.approximate);
    const zoom = options.zoom || (approximate ? 13 : 14);

    map = L.map(containerId).setView([startLat, startLng], zoom);

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors',
      maxZoom: 19
    }).addTo(map);

    if (approximate) {
      circle = L.circle([startLat, startLng], {
        radius: 850,
        color: '#159D87',
        fillColor: '#159D87',
        fillOpacity: 0.16,
        weight: 2
      }).addTo(map);
      if (options.popupText) {
        circle.bindPopup(options.popupText);
      }
    } else {
      marker = L.marker([startLat, startLng], { draggable: !readonly }).addTo(map);
      marker.bindPopup(options.popupText || 'Selected location');

      if (!readonly) {
        marker.on('dragend', function () {
          const position = marker.getLatLng();
          selectedLocation = { latitude: position.lat, longitude: position.lng };
          if (changeCallback) changeCallback({ ...selectedLocation });
        });

        map.on('click', function (event) {
          setLocation(event.latlng.lat, event.latlng.lng, map.getZoom());
          if (changeCallback) changeCallback({ ...selectedLocation });
        });
      }
    }

    return map;
  }

  function setLocation(latitude, longitude, zoom = 15) {
    latitude = Number(latitude);
    longitude = Number(longitude);

    if (!isValidCoords(latitude, longitude)) {
      console.error('Invalid map coordinates.');
      return false;
    }

    selectedLocation = { latitude, longitude };

    if (map) {
      const position = [latitude, longitude];
      if (marker) marker.setLatLng(position);
      if (circle) circle.setLatLng(position);
      map.setView(position, zoom);
    }

    return true;
  }

  function getLocation() {
    return { ...selectedLocation };
  }

  function getMap() {
    return map;
  }

  function destroy() {
    if (map) {
      map.remove();
      map = null;
      marker = null;
      circle = null;
      changeCallback = null;
    }
  }

  return {
    DEFAULT_LOCATION,
    init,
    setLocation,
    getLocation,
    getMap,
    destroy
  };
})();
