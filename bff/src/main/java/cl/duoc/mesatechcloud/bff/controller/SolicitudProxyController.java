package cl.duoc.mesatechcloud.bff.controller;

import cl.duoc.mesatechcloud.bff.dto.SolicitudDTO;
import cl.duoc.mesatechcloud.bff.dto.SolicitudV1Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/v1/solicitudes")
public class SolicitudProxyController {

    private final RestTemplate restTemplate;

    @Value("${ms.solicitudes.url}")
    private String msSolicitudesUrl;

    public SolicitudProxyController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @PostMapping
    public ResponseEntity<SolicitudV1Response> crear(@AuthenticationPrincipal Jwt jwt, @RequestBody Map<String, Object> body) {
        String usuarioId = jwt.getClaimAsString("preferred_username");
        body.put("usuarioId", usuarioId);
        // Contrato v1: siempre crea con canal por defecto WEB (clientes antiguos no envian canalAtencion)
        body.put("canalAtencion", "WEB");

        ResponseEntity<SolicitudDTO> response = restTemplate.postForEntity(
                msSolicitudesUrl + "/v1/solicitudes", body, SolicitudDTO.class
        );
        return ResponseEntity.status(response.getStatusCode())
                .body(SolicitudV1Response.desde(response.getBody()));
    }

    @GetMapping("/mias")
    public ResponseEntity<List<SolicitudV1Response>> listarMias(@AuthenticationPrincipal Jwt jwt) {
        String usuarioId = jwt.getClaimAsString("preferred_username");
        String url = msSolicitudesUrl + "/v1/solicitudes/mias?usuarioId=" + usuarioId;
        ResponseEntity<List<SolicitudDTO>> response = restTemplate.exchange(
                url, HttpMethod.GET, null, new ParameterizedTypeReference<List<SolicitudDTO>>() {}
        );
        List<SolicitudV1Response> resultado = response.getBody().stream()
                .map(SolicitudV1Response::desde)
                .collect(Collectors.toList());
        return ResponseEntity.ok(resultado);
    }

    @PreAuthorize("hasAnyRole('OPERADOR','ADMINISTRADOR')")
    @GetMapping
    public ResponseEntity<List<SolicitudV1Response>> listarTodas() {
        ResponseEntity<List<SolicitudDTO>> response = restTemplate.exchange(
                msSolicitudesUrl + "/v1/solicitudes", HttpMethod.GET, null,
                new ParameterizedTypeReference<List<SolicitudDTO>>() {}
        );
        List<SolicitudV1Response> resultado = response.getBody().stream()
                .map(SolicitudV1Response::desde)
                .collect(Collectors.toList());
        return ResponseEntity.ok(resultado);
    }

    @PreAuthorize("hasAnyRole('OPERADOR','ADMINISTRADOR')")
    @PatchMapping("/{id}/estado")
    public ResponseEntity<Object> cambiarEstado(@PathVariable Long id, @RequestParam String nuevoEstado) {
        String url = msSolicitudesUrl + "/v1/solicitudes/" + id + "/estado?nuevoEstado=" + nuevoEstado;
        try {
            ResponseEntity<Object> respuesta = restTemplate.exchange(url, HttpMethod.PATCH, null, Object.class);
            return ResponseEntity.status(respuesta.getStatusCode()).body(respuesta.getBody());
        } catch (HttpClientErrorException ex) {
            return ResponseEntity.status(ex.getStatusCode()).body(ex.getResponseBodyAsString());
        }
    }
}