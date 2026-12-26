ILI SPACE TRACKER — INSTALLABLE WEB APP

WHAT IS INCLUDED
- Interactive 3D Earth globe.
- Public CelesTrak satellite catalogue groups.
- Satellite position calculation using SGP4.
- Select an observer latitude/longitude or use browser location.
- Select date/time and play a time simulation.
- See satellites geometrically above the local horizon.
- Click a satellite to inspect its calculated position, altitude, speed, azimuth, elevation and range.
- Progressive Web App manifest and service worker.

RUN LOCALLY
1. Extract this ZIP.
2. Open a terminal in the extracted folder.
3. Run: python -m http.server 8000
4. Open http://localhost:8000

INSTALL
- For desktop/mobile installation, host the folder on an HTTPS website (or use localhost).
- Open the site in Chrome or Edge and choose Install app / Add to Home Screen.
- The app needs an internet connection for CesiumJS, satellite.js and current CelesTrak orbital data.

IMPORTANT DATA LIMITATIONS
- Orbital positions are calculated from the latest TLE elements fetched from CelesTrak.
- Selecting an old date does NOT retrieve historical TLEs automatically. Historical results may be inaccurate because old orbital elements are not included in this first version.
- Future positions are predictions based on the fetched elements and become less reliable as time passes.
- "Above horizon" is a geometric calculation, not a guarantee that the satellite is optically visible.
- This is an educational tracker, not a precision navigation, collision-avoidance or operational space-surveillance system.
- CelesTrak availability, CORS policy and rate limits are controlled by that service.
- The 3D globe uses CesiumJS and public Natural Earth imagery; external libraries and map tiles require internet access.

SECURITY / DEPLOYMENT
This first version has no backend, login, API keys or database. Do not place private API keys in the frontend. If you later add a backend, proxy external feeds there and respect provider terms.
