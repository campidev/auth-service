package com.prueba.tareas.service;

import com.prueba.tareas.dto.*;
import com.prueba.tareas.entity.Email;
import com.prueba.tareas.entity.User;
import com.prueba.tareas.exception.TooManyRequestsException;
import com.prueba.tareas.repository.UserRepository;
import com.prueba.tareas.security.JwtService;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.security.SecureRandom;

import java.time.LocalDate;
import java.time.LocalDateTime;

import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    // Dependencias inyectadas
    private final UserRepository userRepository;     // Acceso a la base de datos de usuarios
    private final PasswordEncoder passwordEncoder;  // Codificador de contraseñas (BCrypt)
    private final JwtService jwtService;
    private final Map<String, Bucket> bucketsCache = new ConcurrentHashMap<>();
    private final Bandwidth bandwidth;
    private final EmailService emailService;
    private final HistorialService historialService;
    private final TelegramService telegramService;



    // Constructor con inyección de dependencias
    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService, Bandwidth bandwidth, EmailService emailService, HistorialService historialService, TelegramService telegramService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.bandwidth = bandwidth;
        this.emailService = emailService;
        this.historialService = historialService;
        this.telegramService = telegramService;
    }

    /**
     * Registra un nuevo usuario en el sistema.
     * @param request Datos de registro (username, password, role)
     * @return AuthResponse con el token JWT generado
     */
    public AuthResponse register(RegisterRequest request) {
        // 1. Crear nuevo usuario
        User user = new User();
        user.setUsername(request.username());

        // 2. Codificar la contraseña antes de almacenarla
        user.setPassword(passwordEncoder.encode(request.password()));

        user.setRole(request.role());

        // 3. Guardar en base de datos
        userRepository.save(user);

        // 4. Generar token JWT para el nuevo usuario
        String token = jwtService.generateToken(user);

        return new AuthResponse(token);
    }

    /**
     * Autentica a un usuario existente.
     * @param request Credenciales (username y password)
     * @return AuthResponse con el token JWT
     * @throws UsernameNotFoundException Si el usuario no existe
     * @throws BadCredentialsException Si la contraseña no coincide
     */
    public AuthResponse login(AuthRequest request) {
        String clientIp = getClientIp();
        // 1. Buscar usuario en la base de datos
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> {
                    historialService.guardarHistorial(
                            "28",
                            request.username(), // no puedes usar user.getCedula() si no existe
                            "1",
                            "ok" + clientIp,
                            "CREDENCIALES INVÁLIDAS",
                            "Usuario no encontrado"
                    );
                    return new UsernameNotFoundException("CREDENCIALES INVÁLIDAS");
                });

        if(!user.getEstadoUsuario().equals("ACTIVO")){
            historialService.guardarHistorial("28", Long.toString(user.getCedula()), "1", "ok" + clientIp, "USUARIO NO AUTORIZADO", user.getPrimerNombre() + " " + user.getPrimerApellido());
            throw new UsernameNotFoundException("USUARIO NO AUTORIZADO");
        }

        if(user.getBloqueado() > 3){
            historialService.guardarHistorial("28", Long.toString(user.getCedula()), "1", "ok" + clientIp, "USUARIO BLOQUEADO POR DEMASIADOS INTENTOS", user.getPrimerNombre() + " " + user.getPrimerApellido());
            throw new UsernameNotFoundException("USUARIO BLOQUEADO POR DEMASIADOS INTENTOS, PARA DESBLOQUEARLO DEBES REALIZAR EL PROCESO DE RECUPERACIÓN DE CONTRASEÑA");
        }
        // 2. Verificar contraseña
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            user.setBloqueado(user.getBloqueado() + 1);
            userRepository.save(user);
            historialService.guardarHistorial("28", Long.toString(user.getCedula()), "1", "ok" + clientIp, "CREDENCIALES INVÁLIDAS", user.getPrimerNombre() + " " + user.getPrimerApellido());
            throw new BadCredentialsException("CREDENCIALES INVÁLIDAS");
        }

        if (user.getBloqueado() > 0) {
            user.setBloqueado(0);
            userRepository.save(user);
        }

        if (user.getActivarCambio() == 1 && validarFecha(user.getUltimoCambio())) {
            generarCodigoYGuardar(request.username(),user.getEmail(),60);
        }
        historialService.guardarHistorial("28", Long.toString(user.getCedula()), "1", "ok" + clientIp, "INICIO DE SESION", user.getPrimerNombre() + " " + user.getPrimerApellido());
        telegramService.enviarMensaje("🚨 Nuevo inicio de sesion usuario: "+user.getCedula());

        // 3. Generar y devolver token JWT
        return new AuthResponse(jwtService.generateToken(user));
    }

    public RecoveryResponse recovery(RecoveryRequest request) {
        String clientIp = getClientIp();
        historialService.guardarHistorial("28", "203040", "1", "ok" + clientIp, "se solicita cambio de contraseña", request.username());

        Bucket bucket = bucketsCache.computeIfAbsent(
                clientIp,
                key -> Bucket.builder()
                        .addLimit(bandwidth)
                        .build()
        );

        // Verifica si puede consumir un token
        if (!bucket.tryConsume(1)) {
            long availableTokens = bucket.getAvailableTokens();
            historialService.guardarHistorial("28", "203040", "1", "ok" + clientIp, "Límite de solicitudes excedido", request.username());
            throw new TooManyRequestsException(
                    String.format("Límite de solicitudes excedido, intente de nuevo en una hora")
            );
        }

        telegramService.enviarMensaje("🚨 Nuevo inicio de cambio contraseña usuario: "+request.username());

        String token = "";

        User user = userRepository.findByCedulaAndEmail(Long.parseLong(request.username()),request.email())
                .orElseThrow(() ->{historialService.guardarHistorial("28", "203040", "1", "ok" + clientIp, "Datos incorrectos", request.username()); return new UsernameNotFoundException("Datos incorrectos");});
        if(!user.getEstadoUsuario().equals("ACTIVO")){
            historialService.guardarHistorial("28", Long.toString(user.getCedula()), "1", "ok" + clientIp, "USUARIO NO AUTORIZADO CAMBIO DE CONTRASEÑA", user.getPrimerNombre() + " " + user.getPrimerApellido());
            throw new UsernameNotFoundException("USUARIO NO AUTORIZADO, COMUNÍQUESE CON EL ADMINISTRADOR DE LA PLATAFORMA");
        }
        token = generarCodigoYGuardar(request.username(),request.email(),15);

        historialService.guardarHistorial("28", "203040", "1", "ok" + clientIp, "SE GENERA LINK DE RECUPERACION", request.username());

        return new RecoveryResponse(enviarRecoveryEmail(user,token));
    }

    private String enviarRecoveryEmail(User user,String token){

            String link = "ag/#/reset-password?token="+token;
            String mensaje = "Estimado/a "+user.getPrimerNombre()+" "+user.getPrimerApellido()+". <br>" +
                    "Le informamos que hemos recibido una solicitud para restablecer la contraseña asociada a su cuenta en el Dashboard de la Clínica de Oftalmología Sandiego Medellin<br>" +
                    "Este enlace estará disponible por un periodo limitado de 15 minutos. Transcurrido ese tiempo, será necesario iniciar un nuevo proceso de recuperación.<br>" +
                    "Si usted no ha solicitado esta acción, le recomendamos ignorar este mensaje. Su cuenta permanecerá segura y no se realizarán cambios.<br><br>" +
                    "Para proceder con el cambio de contraseña, haga clic en el siguiente enlace seguro:";

            Email tempEmail = new Email();
            tempEmail.setReceptor(user.getEmail());
            tempEmail.setMensaje(mensaje);
            tempEmail.setPlantilla("");
            tempEmail.setBotones(1);
            tempEmail.setTexto_boton1("Actualizar contraseña");
            tempEmail.setTexto_boton2("");
            tempEmail.setUrl_boton1(link);
            tempEmail.setUrl_boton2("");
            tempEmail.setFk_id_paciente(user.getUsername());
            tempEmail.setVariables("");
            tempEmail.setAsunto("Instrucciones para restablecer tu contraseña");
            tempEmail.setFk_id_notificacion(token);
            tempEmail.setObservacion_gestion("Creado desde firma de consentimientos");
            emailService.guardarEmailId(tempEmail);
        return "Se ha enviado un email con un link de recuperación al correo: "+user.getEmail()+" desde el cual podrás realizar el cambio de contraseña. Recuerda que tiene una validez de 15 minutos, si no lo usas en ese lapso de tiempo, debes solicitar de nuevo otro enlace.";
    }

    public User validateToken(String token) {
        User resetToken = userRepository.findByCodigoRecuperar(token)
                .orElseThrow(() -> new SecurityException("Token inválido"));

        if (resetToken.getVencimientoCodigo().isBefore(LocalDateTime.now())) {
            throw new SecurityException("Token expirado");
        }

        return resetToken;
    }

    // Actualizar contraseña
    public AuthResponse updatePassword(User user, String newPassword) {
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new SecurityException("La nueva contraseña no puede ser igual a la anterior");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setCodigoRecuperar("");
        user.setBloqueado(0);
        userRepository.save(user);
        return new AuthResponse(jwtService.generateToken(user));
    }

    private String getClientIp() {
        HttpServletRequest request =
                ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
                        .getRequest();

        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }

    public boolean validarFecha(String fechaingreso) {

        // Formateador de fecha para analizar la cadena
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        // Convertir la cadena a un objeto LocalDate
        LocalDate fecha = LocalDate.parse(fechaingreso, formatter);

        // Obtener la fecha actual
        LocalDate fechaActual = LocalDate.now();

        // Calcular la fecha hace 3 meses
        LocalDate fechaHaceTresMeses = fechaActual.minusMonths(3);

        // Comparar la fecha ingresada con la fecha hace 3 meses y obtener el resultado como un valor booleano
        boolean esMenorQueTresMeses = fecha.isBefore(fechaHaceTresMeses);

        return esMenorQueTresMeses;
    }

    public String generarCodigoYGuardar(String cedula, String email, int tiempoMinutos) {
        String codigo = generarCodigoRecuperacion(50);

        User usuario = userRepository.findByCedulaAndEmail(Long.parseLong(cedula), email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        usuario.setCodigoRecuperar(codigo);
        usuario.setVencimientoCodigo(LocalDateTime.now().plusMinutes(tiempoMinutos));

        userRepository.save(usuario);

        return codigo;
    }

    public String generarCodigoRecuperacion(int longitud) {
        String caracteres = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder codigo = new StringBuilder();
        Random random = new SecureRandom();

        for (int i = 0; i < longitud; i++) {
            int index = random.nextInt(caracteres.length());
            codigo.append(caracteres.charAt(index));
        }

        return codigo.toString();
    }
}
