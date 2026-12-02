package com.app.mipedido;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.app.mipedido.database.UsuarioRepository;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class CrearUsuario {
    @Test
    public void crear() {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        UsuarioRepository repo = new UsuarioRepository(ctx);
        repo.registrar("admin", "admin@admin.com", "Admin1234");
    }
}
