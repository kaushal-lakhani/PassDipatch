import Keycloak from 'keycloak-js'

const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180',
  realm: import.meta.env.VITE_KEYCLOAK_REALM || 'PassDispatch',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'passdispatch-client'
})

let initPromise = null

export function initKeycloak() {
  if (!initPromise) {
    initPromise = keycloak.init({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      checkLoginIframe: false
    })
  }
  return initPromise
}

export async function getValidToken() {
  if (!keycloak.authenticated) {
    return null
  }
  try {
    await keycloak.updateToken(30)
  } catch {
    await keycloak.login()
    return null
  }
  return keycloak.token
}

export function login() {
  return keycloak.login()
}

export function logout() {
  return keycloak.logout({ redirectUri: window.location.origin })
}

export function getUserInfo() {
  if (!keycloak.authenticated || !keycloak.tokenParsed) {
    return null
  }
  return {
    username: keycloak.tokenParsed.preferred_username || keycloak.subject,
    email: keycloak.tokenParsed.email || '',
    roles: keycloak.tokenParsed.realm_access?.roles || []
  }
}

export default keycloak
