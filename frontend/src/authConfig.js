// Datos de Microsoft Entra ID. Se leen desde frontend/.env (REACT_APP_...) y, si no existen,
// se usan los del tenant del equipo (veronicasanmartin1). Asi cambiar de tenant no obliga a tocar el codigo.
const TENANT_ID = process.env.REACT_APP_ENTRA_TENANT_ID || "36218c1c-0f05-4845-9f7e-b6f4f6a9ccde";
const CLIENT_ID = process.env.REACT_APP_ENTRA_CLIENT_ID || "9fd2e6cb-ff60-4e0c-b508-e37a86ac6d4f";

export const msalConfig = {
  auth: {
    clientId: CLIENT_ID,                                           // Id. de aplicacion (cliente)
    authority: `https://login.microsoftonline.com/${TENANT_ID}`,   // Id. de directorio (inquilino)
    redirectUri: process.env.REACT_APP_REDIRECT_URI || "http://localhost:3000"
  },
  cache: {
    cacheLocation: "sessionStorage"
  }
};

export const loginRequest = {
  scopes: ["openid", "profile", "email"]
};

export const apiRequest = {
  scopes: [`api://${CLIENT_ID}/access_as_user`]                    // URI de id. de aplicacion + scope expuesto
};