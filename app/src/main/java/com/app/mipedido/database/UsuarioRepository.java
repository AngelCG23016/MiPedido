package com.app.mipedido.database;

import android.content.Context;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class UsuarioRepository {
    private final UsuarioDAO dao;
    public UsuarioRepository(Context context) { dao = DatabaseProvider.get(context).usuarioDao(); }

    private String hash(String clave, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), salt, 120000, 256);
        try {
            byte[] bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) { throw new IllegalStateException("No se pudo proteger la contraseña", e); }
        finally { spec.clearPassword(); }
    }
    private void asignarClave(Usuario u, String clave) {
        byte[] salt = new byte[16]; new SecureRandom().nextBytes(salt);
        u.salt = Base64.getEncoder().encodeToString(salt);
        u.passwordHash = hash(clave, salt);
    }
    public Usuario buscar(String nombre) { return dao.porNombre(nombre); }
    public Usuario buscarPorCorreo(String correo) { return dao.porCorreo(correo); }
    public java.util.List<Usuario> todos() { return dao.todos(); }
    public int contar() { return dao.contar(); }
    public Usuario porId(int id) { return dao.porId(id); }
    public Usuario primerAdmin() { return dao.primerAdmin(); }


    public long registrar(String nombre, String email, String clave) {
        return registrar(nombre, email, clave, Usuario.ROL_USER);
    }


    public long registrar(String nombre, String email, String clave, String rol) {
        if (buscar(nombre) != null || buscarPorCorreo(email) != null) return -1;
        Usuario u = new Usuario();
        u.usuario = nombre;
        u.email = email;
        u.rol = Usuario.ROL_ADMIN.equalsIgnoreCase(rol) ? Usuario.ROL_ADMIN : Usuario.ROL_USER;
        asignarClave(u, clave);
        return dao.insertar(u);
    }

    public Usuario autenticar(String correo, String clave) {
        Usuario u = buscarPorCorreo(correo);
        if (u == null) return null;
        byte[] salt = Base64.getDecoder().decode(u.salt);
        String candidate = hash(clave, salt);
        return MessageDigest.isEqual(Base64.getDecoder().decode(candidate), Base64.getDecoder().decode(u.passwordHash)) ? u : null;
    }

    public boolean actualizar(int id, String nombre, String email, String nuevaClave) {
        Usuario u = porId(id); if (u == null) return false;
        Usuario otro = buscar(nombre); if (otro != null && otro.id != id) return false;
        Usuario porCorreo = buscarPorCorreo(email); if (porCorreo != null && porCorreo.id != id) return false;
        u.usuario = nombre; u.email = email;
        if (nuevaClave != null && !nuevaClave.isEmpty()) asignarClave(u, nuevaClave);
        return dao.actualizar(u) == 1;
    }

    public synchronized Usuario vincularCuentaVerificada(
            String nombre,
            String correo,
            String clave,
            String rolServidor
    ) {
        // Este metodo SOLO debe llamarse despues
        // de verificar el JWT con Flask.

        if (nombre == null || correo == null
                || clave == null || clave.isEmpty()) {
            throw new IllegalArgumentException(
                    "Datos de cuenta incompletos"
            );
        }

        String rol;

        if (Usuario.ROL_ADMIN.equalsIgnoreCase(rolServidor)) {
            rol = Usuario.ROL_ADMIN;
        } else if (Usuario.ROL_USER.equalsIgnoreCase(rolServidor)) {
            rol = Usuario.ROL_USER;
        } else {
            throw new IllegalStateException(
                    "Rol del servidor no reconocido"
            );
        }

        Usuario porCorreo = buscarPorCorreo(correo);
        Usuario porNombre = buscar(nombre);

        // Evitar vincular dos cuentas locales diferentes.
        if (porCorreo != null && porNombre != null
                && porCorreo.id != porNombre.id) {
            throw new IllegalStateException(
                    "Conflicto entre usuario y correo local"
            );
        }

        // Si el nombre ya existe con otro correo,
        // NO vincular automaticamente.
        if (porNombre != null && porCorreo == null) {
            throw new IllegalStateException(
                    "El nombre pertenece a otra cuenta local"
            );
        }

        if (porCorreo != null) {

            // No mezclar cuentas con nombres diferentes.
            if (!porCorreo.usuario.equalsIgnoreCase(nombre)) {
                throw new IllegalStateException(
                        "El correo local pertenece a otro usuario"
                );
            }

            // Conservamos el ID local.
            // Actualizamos el hash usando la contraseña
            // que Flask acaba de autenticar.
            asignarClave(porCorreo, clave);

            porCorreo.rol = rol;

            if (dao.actualizar(porCorreo) != 1) {
                throw new IllegalStateException(
                        "No se pudo actualizar la cuenta local"
                );
            }

            return dao.porId(porCorreo.id);
        }

        // Cuenta válida en Flask que no existe en Room.
        Usuario nuevo = new Usuario();

        nuevo.usuario = nombre;
        nuevo.email = correo;
        nuevo.rol = rol;

        asignarClave(nuevo, clave);

        long id = dao.insertar(nuevo);

        if (id <= 0) {
            throw new IllegalStateException(
                    "No se pudo crear la copia local"
            );
        }

        return dao.porId((int) id);
    }

}
