/**
 * Build Android (APK de développement) : l'app pointe vers le backend
 * en cours de développement via son IP locale (LAN).
 *
 * Remplacer DEV_LAN_IP par l'adresse IPv4 de la machine qui héberge le
 * backend (Windows : `ipconfig` → « Adresse IPv4 » ; le téléphone et la
 * machine doivent être sur le même réseau Wi-Fi).
 */
const DEV_LAN_IP = '192.168.1.42';

export const environment = {
  production: false,
  apiBaseUrl: `http://${DEV_LAN_IP}:8080/api/v1`
};
