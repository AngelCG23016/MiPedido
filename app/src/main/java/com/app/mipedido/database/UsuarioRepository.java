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
        return registrar(nombre, email, clave, contar() == 0 ? Usuario.ROL_ADMIN : Usuario.ROL_USER);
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

    public void asegurarAdminInicial() {
        if (primerAdmin() == null && buscarPorCorreo("admin@mipedido.com") == null) {
            registrar("admin", "admin@mipedido.com", "Admin1234", Usuario.ROL_ADMIN);
        }
    }
}
