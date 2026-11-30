export const msalConfig = {
  auth: {
    /* este se cambia en azure por organizacion Id. de aplicación (cliente) */
    clientId: "bc3aa0d0-92e1-458a-9dfe-f88b7945db38",
     /* este se cambia en azure Id. de directorio (inquilino) despues de .com/ */
    authority: "https://login.microsoftonline.com/027240aa-23db-42e4-9d64-6c3690c2c740",
    redirectUri: "http://localhost:3000"
  },
  cache: {
    cacheLocation: "sessionStorage"
  }
};

export const loginRequest = {
  scopes: ["openid", "profile", "email"]
};

export const apiRequest = {
  scopes: ["api://bc3aa0d0-92e1-458a-9dfe-f88b7945db38/access_as_user"]
  /* este se cambia en azure por URI de id. de aplicación*/
};