package com.app.mipedido.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.app.mipedido.data.model.CartItem;
import com.app.mipedido.data.model.Order;
import com.app.mipedido.data.model.OrderItem;
import com.app.mipedido.data.model.Product;
import com.app.mipedido.data.model.User;

@Database(entities = {User.class, Product.class, CartItem.class, Order.class, OrderItem.class},
        version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    public abstract UserDao userDao();
    public abstract ProductDao productDao();
    public abstract CartItemDao cartItemDao();
    public abstract OrderDao orderDao();
    public abstract OrderItemDao orderItemDao();

    public static AppDatabase get(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "mipedido.db")
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}