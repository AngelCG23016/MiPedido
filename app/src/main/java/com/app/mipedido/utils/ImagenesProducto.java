package com.app.mipedido.utils;

import android.content.Context;
import android.net.Uri;

import com.app.mipedido.api.ApiClient;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.net.URL;
import java.net.HttpURLConnection;

import java.io.ByteArrayOutputStream;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import android.graphics.Bitmap;
import android.graphics.ImageDecoder;

import java.util.UUID;

public final class ImagenesProducto {

    private static final long MAX_BYTES =
            5L * 1024 * 1024;

    private ImagenesProducto() {
    }

    private static File carpeta(Context context) {

        return new File(
                context.getFilesDir(),
                "imagenes_productos"
        );
    }

    public static boolean esDescargada(
            Context context,
            String imagen
    ) {

        if (imagen == null || imagen.isEmpty()) {
            return false;
        }

        String prefijo = Uri.fromFile(
                carpeta(context)
        ).toString() + "/";

        return imagen.startsWith(prefijo);
    }

    public static String descargar(
            Context context,
            String url
    ) throws IOException {

        if (url == null || url.isEmpty()) {
            return "";
        }

        String prefijo =
                ApiClient.BASE_URL + "imagenes/";

        if (!url.startsWith(prefijo)) {
            throw new IOException(
                    "Servidor de imagen no permitido"
            );
        }

        String nombre =
                url.substring(prefijo.length());

        if (!nombre.matches("[a-f0-9]{64}\\.jpg")) {
            throw new IOException(
                    "Nombre de imagen invalido"
            );
        }

        File directorio = carpeta(context);

        if (!directorio.exists()
                && !directorio.mkdirs()) {

            throw new IOException(
                    "No se pudo crear el directorio"
            );
        }

        File destino = new File(
                directorio,
                nombre
        );

        if (destino.isFile()
                && destino.length() > 0) {

            return Uri.fromFile(destino).toString();
        }

        HttpURLConnection conexion =
                (HttpURLConnection)
                        new URL(url).openConnection();

        conexion.setConnectTimeout(15000);
        conexion.setReadTimeout(25000);
        conexion.setInstanceFollowRedirects(false);

        File temporal = null;

        try {

            if (conexion.getResponseCode() != 200) {
                throw new IOException(
                        "Error descargando imagen"
                );
            }

            if (conexion.getContentLengthLong()
                    > MAX_BYTES) {

                throw new IOException(
                        "Imagen demasiado grande"
                );
            }

            temporal = File.createTempFile(
                    "imagen_",
                    ".tmp",
                    directorio
            );

            try (
                    InputStream entrada =
                            conexion.getInputStream();

                    FileOutputStream salida =
                            new FileOutputStream(temporal)
            ) {

                byte[] buffer = new byte[8192];

                int leidos;
                long total = 0;

                while ((leidos =
                        entrada.read(buffer)) != -1) {

                    total += leidos;

                    if (total > MAX_BYTES) {
                        throw new IOException(
                                "Imagen demasiado grande"
                        );
                    }

                    salida.write(
                            buffer,
                            0,
                            leidos
                    );
                }

                if (total == 0) {
                    throw new IOException(
                            "Imagen vacia"
                    );
                }
            }

            if (!temporal.renameTo(destino)) {
                throw new IOException(
                        "No se pudo guardar la imagen"
                );
            }

            return Uri.fromFile(destino).toString();

        } finally {

            conexion.disconnect();

            if (temporal != null
                    && temporal.exists()) {

                temporal.delete();
            }
        }
    }


    public static MultipartBody.Part prepararSubida(
            Context context,
            String imagen
    ) throws IOException {

        if (imagen == null || imagen.isEmpty()) {
            throw new IOException("No hay imagen seleccionada");
        }

        Uri uri = Uri.parse(imagen);

        try (
                InputStream entrada =
                        context.getContentResolver()
                                .openInputStream(uri);

                ByteArrayOutputStream salida =
                        new ByteArrayOutputStream()
        ) {

            if (entrada == null) {
                throw new IOException(
                        "No se pudo abrir la imagen"
                );
            }

            byte[] buffer = new byte[8192];

            int leidos;
            long total = 0;

            while ((leidos = entrada.read(buffer)) != -1) {

                total += leidos;

                if (total > MAX_BYTES) {
                    throw new IOException(
                            "La imagen supera los 5 MB"
                    );
                }

                salida.write(buffer, 0, leidos);
            }

            if (total == 0) {
                throw new IOException("Imagen vacia");
            }

            RequestBody cuerpo = RequestBody.create(
                    MediaType.parse("application/octet-stream"),
                    salida.toByteArray()
            );

            return MultipartBody.Part.createFormData(
                    "imagen",
                    "producto",
                    cuerpo
            );
        }
    }


    public static String prepararImagenLocal(
            Context context,
            Uri uri
    ) throws IOException {

        if (uri == null) {
            throw new IOException(
                    "No se selecciono una imagen"
            );
        }

        File directorio = new File(
                context.getFilesDir(),
                "imagenes_pendientes"
        );

        if (!directorio.exists()
                && !directorio.mkdirs()) {

            throw new IOException(
                    "No se pudo crear la carpeta"
            );
        }

        Bitmap bitmap = null;
        File destino = null;

        boolean guardado = false;

        try {

            ImageDecoder.Source origen =
                    ImageDecoder.createSource(
                            context.getContentResolver(),
                            uri
                    );

            bitmap = ImageDecoder.decodeBitmap(
                    origen,
                    (decoder, info, source) -> {

                        decoder.setAllocator(
                                ImageDecoder.ALLOCATOR_SOFTWARE
                        );

                        int ancho =
                                info.getSize().getWidth();

                        int alto =
                                info.getSize().getHeight();

                        float escala = Math.min(
                                1f,
                                1200f / Math.max(ancho, alto)
                        );

                        decoder.setTargetSize(
                                Math.max(
                                        1,
                                        Math.round(ancho * escala)
                                ),
                                Math.max(
                                        1,
                                        Math.round(alto * escala)
                                )
                        );
                    }
            );

            destino = new File(
                    directorio,
                    UUID.randomUUID() + ".jpg"
            );

            try (
                    FileOutputStream salida =
                            new FileOutputStream(destino)
            ) {

                boolean resultado = bitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        85,
                        salida
                );

                if (!resultado) {
                    throw new IOException(
                            "No se pudo convertir la imagen"
                    );
                }
            }

            if (destino.length() == 0
                    || destino.length() > MAX_BYTES) {

                throw new IOException(
                        "Tamano de imagen invalido"
                );
            }

            guardado = true;

            return Uri.fromFile(destino).toString();

        } finally {

            if (bitmap != null) {
                bitmap.recycle();
            }

            if (!guardado && destino != null) {
                destino.delete();
            }
        }
    }


}
