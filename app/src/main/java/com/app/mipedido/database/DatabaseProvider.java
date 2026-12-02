package com.app.mipedido.database;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Room;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

public final class DatabaseProvider {

    private static volatile AppDatabase instance;

    private DatabaseProvider() {
    }

    private static final Migration MIGRATION_1_2 =
            new Migration(1, 2) {

                @Override
                public void migrate(
                        @NonNull SupportSQLiteDatabase db
                ) {

                    db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `usuarios` (" +
                                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                    "`usuario` TEXT NOT NULL, " +
                                    "`email` TEXT NOT NULL, " +
                                    "`passwordHash` TEXT NOT NULL, " +
                                    "`salt` TEXT NOT NULL)"
                    );

                    db.execSQL(
                            "CREATE UNIQUE INDEX IF NOT EXISTS " +
                                    "`index_usuarios_usuario` " +
                                    "ON `usuarios` (`usuario`)"
                    );
                }
            };

    private static final Migration MIGRATION_2_3 =
            new Migration(2, 3) {

                @Override
                public void migrate(
                        @NonNull SupportSQLiteDatabase db
                ) {

                    db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `operaciones_sync` (" +
                                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                    "`productoId` INTEGER NOT NULL, " +
                                    "`tipo` TEXT, " +
                                    "`datosJson` TEXT)"
                    );
                }
            };

    private static final Migration MIGRATION_3_4 =
            new Migration(3, 4) {

                @Override
                public void migrate(
                        @NonNull SupportSQLiteDatabase db
                ) {

                    db.execSQL(
                            "ALTER TABLE `usuarios` " +
                                    "ADD COLUMN `rol` TEXT NOT NULL DEFAULT 'USER'"
                    );

                    db.execSQL(
                            "UPDATE `usuarios` " +
                                    "SET `rol` = 'ADMIN' " +
                                    "WHERE `id` = " +
                                    "(SELECT MIN(`id`) FROM `usuarios`)"
                    );
                }
            };

    private static final Migration MIGRATION_4_5 =
            new Migration(4, 5) {

                @Override
                public void migrate(
                        @NonNull SupportSQLiteDatabase db
                ) {

                    db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `pedidos` (" +
                                    "`id` TEXT NOT NULL, " +
                                    "`usuarioId` INTEGER NOT NULL, " +
                                    "`fecha` TEXT, " +
                                    "`estado` TEXT, " +
                                    "`total` REAL NOT NULL, " +
                                    "`itemsJson` TEXT, " +
                                    "PRIMARY KEY(`id`))"
                    );
                }
            };

    // BD
    private static final Migration MIGRATION_5_6 =
            new Migration(5, 6) {

                @Override
                public void migrate(
                        @NonNull SupportSQLiteDatabase db
                ) {

                    db.execSQL(
                            "ALTER TABLE `productos` " +
                                    "ADD COLUMN `idRemoto` TEXT"
                    );

                    db.execSQL(
                            "UPDATE `productos` " +
                                    "SET `idRemoto` = CAST(`id` AS TEXT)"
                    );
                }
            };

    private static final Migration MIGRATION_6_7 =
            new Migration(6, 7) {

                @Override
                public void migrate(
                        @NonNull SupportSQLiteDatabase db
                ) {

                    db.execSQL(
                            "ALTER TABLE `productos` " +
                                    "ADD COLUMN `genero` TEXT"
                    );
                }
            };

    private static final Migration MIGRATION_7_8 =
            new Migration(7, 8) {

                @Override
                public void migrate(
                        @NonNull SupportSQLiteDatabase db
                ) {

                    db.execSQL(
                            "ALTER TABLE `pedidos` " +
                                    "ADD COLUMN `nombreCliente` TEXT"
                    );
                    db.execSQL(
                            "ALTER TABLE `pedidos` " +
                                    "ADD COLUMN `emailCliente` TEXT"
                    );
                }
            };

    private static final Migration MIGRATION_8_9 =
            new Migration(8, 9) {

                @Override
                public void migrate(
                        @NonNull SupportSQLiteDatabase db
                ) {

                    db.execSQL(
                            "ALTER TABLE `productos` " +
                                    "ADD COLUMN `descripcion` TEXT"
                    );
                    db.execSQL(
                            "ALTER TABLE `productos` " +
                                    "ADD COLUMN `tallas` TEXT"
                    );
                    db.execSQL(
                            "ALTER TABLE `productos` " +
                                    "ADD COLUMN `colores` TEXT"
                    );
                }
            };

    public static AppDatabase get(Context context) {

        if (instance == null) {

            synchronized (DatabaseProvider.class) {

                if (instance == null) {

                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "inventario.db"
                            )
                            .addMigrations(
                                    MIGRATION_1_2,
                                    MIGRATION_2_3,
                                    MIGRATION_3_4,
                                    MIGRATION_4_5,
                                    MIGRATION_5_6,
                                    MIGRATION_6_7,
                                    MIGRATION_7_8,
                                    MIGRATION_8_9
                            )
                            .allowMainThreadQueries()
                            .build();
                }
            }
        }

        return instance;
    }
}
