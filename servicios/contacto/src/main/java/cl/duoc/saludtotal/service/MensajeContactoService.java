package cl.duoc.saludtotal.service;

import cl.duoc.saludtotal.dto.MensajeContactoRequest;
import cl.duoc.saludtotal.exception.RecursoNoEncontradoException;
import cl.duoc.saludtotal.model.EstadoMensaje;
import cl.duoc.saludtotal.model.MensajeContacto;
import cl.duoc.saludtotal.repository.MensajeContactoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MensajeContactoService {

    private final MensajeContactoRepository repo;

    public MensajeContactoService(MensajeContactoRepository repo) {
        this.repo = repo;
    }

    public MensajeContacto crear(MensajeContactoRequest req) {
        MensajeContacto m = new MensajeContacto();
        m.setNombre(req.nombre().trim());
        m.setEmail(req.email());
        m.setTelefono(req.telefono());
        m.setMotivo(req.motivo());
        m.setMensaje(req.mensaje().trim());
        return repo.save(m);
    }

    /** Lista los mensajes, los más nuevos primero. Filtro opcional por estado. */
    public List<MensajeContacto> listar(EstadoMensaje estado) {
        return repo.findAll(Sort.by(Sort.Direction.DESC, "fecha")).stream()
                .filter(m -> estado == null || m.getEstado() == estado)
                .toList();
    }

    public MensajeContacto obtener(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Mensaje no encontrado: " + id));
    }

    public MensajeContacto marcarRespondido(Long id) {
        MensajeContacto m = obtener(id);
        m.setEstado(EstadoMensaje.RESPONDIDO);
        return repo.save(m);
    }

    public void eliminar(Long id) {
        repo.delete(obtener(id));
    }
}