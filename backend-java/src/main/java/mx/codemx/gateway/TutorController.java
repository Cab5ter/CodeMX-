package mx.codemx.gateway;

import jakarta.validation.Valid;
import java.util.Map;
import mx.codemx.modules.tutor.TutorPythonService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tutor")
public class TutorController {

    private final TutorPythonService tutor;

    public TutorController(TutorPythonService tutor) {
        this.tutor = tutor;
    }

    @PostMapping
    public Map<String, String> conversar(@Valid @RequestBody TutorPythonService.Peticion peticion) {
        return Map.of("respuesta", tutor.responder(peticion));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> errorDelTutor(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("error", error.getReason()));
    }
}
