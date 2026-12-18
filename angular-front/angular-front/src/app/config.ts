// Tout passe par la gateway
export const API = 'http://localhost:9999';
export const CREDIT_API = API + '/CREDIT-SERVICE/api';
export const NOTIFICATION_API = API + '/NOTIFICATION-SERVICE/api';

export const KEYCLOAK = {
  url: 'http://localhost:8080',
  realm: 'ebank',
  clientId: 'ebank-angular',
};
