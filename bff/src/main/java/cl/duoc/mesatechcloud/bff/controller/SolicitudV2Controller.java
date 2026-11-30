package cl.duoc.mesatechcloud.bff.controller;

import cl.duoc.mesatechcloud.bff.dto.SolicitudDTO;
import cl.duoc.mesatechcloud.bff.dto.SolicitudV2Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/v2/solicitudes")
public class SolicitudV2Controller {

    private final RestTemplate restTemplate;

    @Value("${ms.solicitudes.url}")
    private String msSolicitudesUrl;

    public SolicitudV2Controller(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @PostMapping
    public ResponseEntity<SolicitudV2Response> crear(@AuthenticationPrincipal Jwt jwt, @RequestBody Map<String, Object> body) {
        String usuarioId = jwt.getClaimAsString("preferred_username");
        body.put("usuarioId", usuarioId);
        // Contrato v2: respeta canalAtencion enviado (WEB, CALL_CENTER, WHATSAPP, CORREO, PRESENCIAL) o WEB por defecto
        ResponseEntity<SolicitudDTO> response = restTemplate.postForEntity(
                msSolicitudesUrl + "/v1/solicitudes", body, SolicitudDTO.class
        );
        return ResponseEntity.status(response.getStatusCode())
                .body(SolicitudV2Response.desde(response.getBody()));
    }

    @GetMapping("/mias")
    public ResponseEntity<List<SolicitudV2Response>> listarMias(@AuthenticationPrincipal Jwt jwt) {
        String usuarioId = jwt.getClaimAsString("preferred_username");
        String url = msSolicitudesUrl + "/v1/solicitudes/mias?usuarioId=" + usuarioId;
        ResponseEntity<List<SolicitudDTO>> response = restTemplate.exchange(
                url, HttpMethod.GET, null, new ParameterizedTypeReference<List<SolicitudDTO>>() {}
        );
        List<SolicitudV2Response> resultado = response.getBody().stream()
                .map(SolicitudV2Response::desde)
                .collect(Collectors.toList());
        return ResponseEntity.ok(resultado);
    }

    @PreAuthorize("hasAnyRole('OPERADOR','ADMINISTRADOR')")
    @GetMapping
    public ResponseEntity<List<SolicitudV2Response>> listarTodas() {
        ResponseEntity<List<SolicitudDTO>> response = restTemplate.exchange(
                msSolicitudesUrl + "/v1/solicitudes",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<SolicitudDTO>>() {}
        );

        List<SolicitudV2Response> resultado = response.getBody().stream()
                .map(SolicitudV2Response::desde)
                .collect(Collectors.toList());

        return ResponseEntity.ok(resultado);
    }
}