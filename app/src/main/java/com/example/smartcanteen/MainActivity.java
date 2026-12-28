
package com.example.smartcanteen;

import android.app.*;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.TextWatcher;
import android.text.Editable;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.content.ContentValues;
import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {

    private final int GREEN = Color.rgb(36,75,55);
    private final int DARK = Color.rgb(23,53,38);
    private final int BG = Color.rgb(246,243,233);
    private final int SAGE = Color.rgb(220,232,217);
    private final int GRAY = Color.rgb(123,132,125);

    private DB db;
    private LinearLayout root, content;
    private String role = "Customer", user = "Guest";
    private final HashMap<Integer,Integer> cart = new HashMap<>();

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        db = new DB(this);
        showLogin();
    }

    private void base(String title) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        TextView bar = text("🌿 SMARTCANTEEN     " + title,18,Color.WHITE,true);
        bar.setBackgroundColor(DARK);
        bar.setPadding(18,20,18,20);
        root.addView(bar);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(18,18,18,28);
        scroll.addView(content);

        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
    }

    private TextView text(String s,int size,int color,boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);

        if(bold) t.setTypeface(null,Typeface.BOLD);

        t.setPadding(3,7,3,7);
        return t;
    }

    private void heading(String s) {
        content.addView(text(s,23,DARK,true));
    }

    private Button btn(String s,Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundResource(R.drawable.bg_button);
        b.setOnClickListener(v -> r.run());

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,7,0,7);
        content.addView(b,p);

        return b;
    }

    private EditText edit(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        content.addView(e);
        return e;
    }

    private void showLogin() {
        base("WELCOME");

        heading("Welcome to SmartCanteen");
        content.addView(text(
                "Fresh food. Happy moments.",
                16,GRAY,false));

        EditText name = edit("Enter your name");

        Spinner sp = new Spinner(this);
        String[] roles = {"Customer","Cashier","Admin"};

        sp.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                roles));

        content.addView(text("Select role",15,DARK,true));
        content.addView(sp);

        btn("Continue →",() -> {
            user = name.getText().toString().trim();
            if(user.isEmpty()) user = "Guest";

            role = sp.getSelectedItem().toString();

            if(role.equals("Admin")) showAdmin();
            else if(role.equals("Cashier")) showCashier();
            else showMenu();
        });

        content.addView(text(
                "College project demo login.",
               13,GRAY,false));
    }

    // CUSTOMER HOME SCREEN

    private void showMenu() {
        base("FOOD MENU");

        heading("Hello, " + user + " 👋");

        content.addView(text(
                "What would you like to eat today?",
               15,GRAY,false));

        // Search box

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("🔍  Search your favourite food");
        search.setTextSize(15);
        search.setPadding(16,10,16,10);
        search.setBackgroundResource(R.drawable.bg_card);

        LinearLayout.LayoutParams searchParams =
                new LinearLayout.LayoutParams(-1,-2);
        searchParams.setMargins(0,15,0,15);
        content.addView(search,searchParams);

        // Category buttons

        content.addView(text(
                "Explore categories",
               18,DARK,true));

        LinearLayout categories = new LinearLayout(this);
        categories.setOrientation(LinearLayout.HORIZONTAL);

        String[] types = {"All","Snacks","Meals","Drinks"};

        for(String type : types) {
            Button b = new Button(this);
            b.setText(type);
            b.setAllCaps(false);
            b.setTextSize(12);
            b.setTextColor(GREEN);
            b.setBackgroundResource(R.drawable.bg_food);

            LinearLayout.LayoutParams p =
                    new LinearLayout.LayoutParams(-2,-2);
            p.setMargins(3,5,5,10);
            categories.addView(b,p);

            b.setOnClickListener(v -> {
                showFoodCards(search.getText().toString(),type);
            });
        }

        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        horizontal.setHorizontalScrollBarEnabled(false);
        horizontal.addView(categories);
        content.addView(horizontal);

        content.addView(text(
                "Popular menu",
               20,DARK,true));

        LinearLayout foodArea = new LinearLayout(this);
        foodArea.setOrientation(LinearLayout.VERTICAL);
        content.addView(foodArea);

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(
                    CharSequence s,int start,int count,int after) {}

            public void onTextChanged(
                    CharSequence s,int start,int before,int count) {
                showFoodCards(s.toString(),"All");
            }

            public void afterTextChanged(Editable e) {}
        });

        // Store food area for refreshing search results
        menuFoodArea = foodArea;

        showFoodCards("","All");

        btn("🛒  View Cart ("+cartCount()+")",this::showCart);
        btn("Logout",this::showLogin);
    }

    private LinearLayout menuFoodArea;

    private void showFoodCards(String query,String category) {

        if(menuFoodArea == null) return;

        menuFoodArea.removeAllViews();

        Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT id,name,description,price FROM food " +
                "WHERE active=1 ORDER BY name",null);

        boolean found = false;

        while(c.moveToNext()) {

            final int id = c.getInt(0);
            String name = c.getString(1);
            String description = c.getString(2);
            double price = c.getDouble(3);

            String lower = name.toLowerCase(Locale.ROOT);
            boolean matches = lower.contains(
                    query.toLowerCase(Locale.ROOT));

            boolean categoryMatch =
                    category.equals("All")
                    || (category.equals("Snacks") &&
                    (lower.contains("sandwich") ||
                     lower.contains("burger") ||
                     lower.contains("roll")))
                    || (category.equals("Meals") &&
                    lower.contains("dosa"))
                    || (category.equals("Drinks") &&
                    lower.contains("coffee"));

            if(!matches || !categoryMatch) continue;

            found = true;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setPadding(12,12,12,12);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card);

            LinearLayout.LayoutParams cp =
                    new LinearLayout.LayoutParams(-1,-2);
            cp.setMargins(0,6,0,10);
            card.setLayoutParams(cp);

            // Food illustration

            TextView emoji = text(
                    foodEmoji(name),
                   35,GREEN,true);

            emoji.setGravity(Gravity.CENTER);
            emoji.setBackgroundResource(R.drawable.bg_food);

            LinearLayout.LayoutParams ep =
                    new LinearLayout.LayoutParams(75,85);
            ep.setMargins(0,0,12,0);
            card.addView(emoji,ep);

            // Food information

            LinearLayout details = new LinearLayout(this);
            details.setOrientation(LinearLayout.VERTICAL);

            TextView foodName = text(name,16,DARK,true);
            TextView desc = text(description,12,GRAY,false);
            TextView cost = text("₹"+money(price),17,GREEN,true);

            details.addView(foodName);
            details.addView(desc);
            details.addView(cost);

            Button add = new Button(this);
            add.setText("+ Add");
            add.setAllCaps(false);
            add.setTextColor(Color.WHITE);
            add.setBackgroundResource(R.drawable.bg_button);

            add.setOnClickListener(v -> {
                cart.put(id,cart.getOrDefault(id,0)+1);
                Toast.makeText(
                        this,
                        name+" added to cart",
                        Toast.LENGTH_SHORT).show();
            });

            details.addView(add);

            card.addView(details,
                    new LinearLayout.LayoutParams(0,-2,1));

            menuFoodArea.addView(card);
        }

        c.close();

        if(!found) {
            menuFoodArea.addView(text(
                    "No food items found.",
                   15,GRAY,false));
        }
    }

    private String foodEmoji(String name) {
        String n = name.toLowerCase(Locale.ROOT);

        if(n.contains("sandwich")) return "🥪";
        if(n.contains("dosa")) return "🥞";
        if(n.contains("burger")) return "🍔";
        if(n.contains("roll")) return "🌯";
        if(n.contains("coffee")) return "☕";

        return "🍽️";
    }

    private int cartCount() {
        int n = 0;
        for(int x : cart.values()) n += x;
        return n;
    }

    private double cartTotal() {
        double total = 0;
        SQLiteDatabase r = db.getReadableDatabase();

        for(Map.Entry<Integer,Integer> e : cart.entrySet()) {
            Cursor c = r.rawQuery(
                    "SELECT price FROM food WHERE id=?",
                    new String[]{""+e.getKey()});

            if(c.moveToFirst())
                total += c.getDouble(0)*e.getValue();

            c.close();
        }

        return total;
    }

    private void showCart() {
        base("YOUR CART");
        heading("Order summary");

        SQLiteDatabase r = db.getReadableDatabase();

        if(cart.isEmpty()) {
            content.addView(text(
                    "Your cart is empty.",
                   16,GRAY,false));
        }

        for(Map.Entry<Integer,Integer> e :
                new ArrayList<>(cart.entrySet())) {

            Cursor c = r.rawQuery(
                    "SELECT name,price FROM food WHERE id=?",
                    new String[]{""+e.getKey()});

            if(c.moveToFirst()) {
                content.addView(text(
                        c.getString(0)+" × "+e.getValue()+
                        "     ₹"+money(c.getDouble(1)*e.getValue()),
                       16,DARK,true));
            }

            c.close();
        }

        content.addView(text(
                "Total: ₹"+money(cartTotal()),
               22,GREEN,true));

        if(!cart.isEmpty())
            btn("Place order →",this::checkout);

        btn("Back to menu",this::showMenu);
    }

    private void checkout() {
        base("CHECKOUT");
        heading("Choose payment method");

        Spinner pay = new Spinner(this);
        String[] methods = {
                "Cash",
                "UPI (demo)",
                "Online payment (demo)"
        };

        pay.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                methods));

        content.addView(pay);

        content.addView(text(
                "Amount payable: ₹"+money(cartTotal()),
               20,GREEN,true));

        btn("Confirm order",() -> {

            String method = pay.getSelectedItem().toString();

            long orderId = db.createOrder(user,method,cart);
            cart.clear();

            base("ORDER PLACED");
            heading("Thank you, "+user+"!");

            content.addView(text(
                    "Your order #"+orderId+" has been placed.",
                   18,DARK,true));

            content.addView(text(
                    "Payment: "+method,
                   15,GRAY,false));

            content.addView(text(
                    "College-project payment simulation. No money charged.",
                   13,GRAY,false));

            btn("Back to menu",this::showMenu);
        });
    }

    // ADMIN DASHBOARD

    private void showAdmin() {
        base("ADMIN DASHBOARD");
        heading("Admin dashboard");

        content.addView(text(
                "Manage menu items and review orders.",
               15,GRAY,false));

        btn("Add food item",this::addFood);
        btn("View all orders",() -> showOrders(true));
        btn("View food menu",this::showMenu);
        btn("Logout",this::showLogin);

        Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT id,name,price,active FROM food ORDER BY id",
                null);

        while(c.moveToNext()) {
            int id = c.getInt(0);
            String name = c.getString(1);
            double price = c.getDouble(2);
            int active = c.getInt(3);

            content.addView(text(
                    name+" • ₹"+money(price)+
                    (active==1?" • Active":" • Hidden"),
                   16,DARK,true));

            btn((active==1?"Hide ":"Show ")+name,() -> {
                ContentValues v = new ContentValues();
                v.put("active",active==1?0:1);

                db.getWritableDatabase().update(
                        "food",v,"id=?",
                        new String[]{""+id});

                showAdmin();
            });
        }

        c.close();
    }

    private void addFood() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        EditText n = new EditText(this);
        n.setHint("Food name");

        EditText d = new EditText(this);
        d.setHint("Description");

        EditText p = new EditText(this);
        p.setHint("Price");
        p.setInputType(8194);

        box.addView(n);
        box.addView(d);
        box.addView(p);

        new AlertDialog.Builder(this)
                .setTitle("Add food item")
                .setView(box)
                .setPositiveButton("Save",(a,b) -> {
                    try {
                        ContentValues v = new ContentValues();
                        v.put("name",n.getText().toString().trim());
                        v.put("description",d.getText().toString().trim());
                        v.put("price",Double.parseDouble(
                                p.getText().toString()));
                        v.put("active",1);

                        if(v.getAsString("name").isEmpty())
                            throw new Exception();

                        db.getWritableDatabase().insert(
                                "food",null,v);

                        showAdmin();

                    } catch(Exception ex) {
                        Toast.makeText(
                                this,
                                "Enter a name and valid price",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancel",null)
                .show();
    }

    // CASHIER DASHBOARD

    private void showCashier() {
        base("CASHIER DASHBOARD");
        heading("Orders for cashier");

        showOrderRows(false);

        btn("Refresh",this::showCashier);
        btn("Logout",this::showLogin);
    }

    private void showOrders(boolean admin) {
        base("ALL ORDERS");
        heading("Order history");

        showOrderRows(admin);

        btn("Back",admin?this::showAdmin:this::showCashier);
    }

    private void showOrderRows(boolean admin) {
        Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT id,customer,total,payment,status,created " +
                "FROM orders ORDER BY id DESC",null);

        if(c.getCount()==0)
            content.addView(text(
                    "No orders yet.",16,GRAY,false));

        while(c.moveToNext()) {
            final int id = c.getInt(0);

            LinearLayout card = card();

            card.addView(text(
                    "Order #"+id+" • ₹"+money(c.getDouble(2)),
                   18,DARK,true));

            card.addView(text(
                    "Customer: "+c.getString(1)+
                    "\nPayment: "+c.getString(3)+
                    "\nStatus: "+c.getString(4)+
                    "\nDate: "+c.getString(5),
                   14,GRAY,false));

            if(!c.getString(4).equals("Completed")) {
                Button done = new Button(this);
                done.setText("Mark completed");

                done.setOnClickListener(v -> {
                    ContentValues values = new ContentValues();
                    values.put("status","Completed");

                    db.getWritableDatabase().update(
                            "orders",values,"id=?",
                            new String[]{""+id});

                    if(admin) showOrders(true);
                    else showCashier();
                });

                card.addView(done);
            }

            content.addView(card);
        }

        c.close();
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(14,12,14,12);
        l.setBackgroundResource(R.drawable.bg_card);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1,-2);

        p.setMargins(0,7,0,7);
        l.setLayoutParams(p);

        return l;
    }

    private String money(double x) {
        return String.format(Locale.US,"%.2f",x);
    }

    // LOCAL DATABASE

    private static class DB extends SQLiteOpenHelper {

        DB(Context c) {
            super(c,"smartcanteen.db",null,1);
        }

        public void onCreate(SQLiteDatabase d) {
            d.execSQL(
                    "CREATE TABLE food("+
                    "id INTEGER PRIMARY KEY AUTOINCREMENT,"+
                    "name TEXT,description TEXT,price REAL,active INTEGER)");

            d.execSQL(
                    "CREATE TABLE orders("+
                    "id INTEGER PRIMARY KEY AUTOINCREMENT,"+
                    "customer TEXT,total REAL,payment TEXT,"+
                    "status TEXT,created TEXT)");

            d.execSQL(
                    "CREATE TABLE order_items("+
                    "id INTEGER PRIMARY KEY AUTOINCREMENT,"+
                    "order_id INTEGER,food_id INTEGER,"+
                    "quantity INTEGER,price REAL)");

            seed(d,"Veg Sandwich",
                    "Grilled sandwich with vegetables",70);

            seed(d,"Masala Dosa",
                    "Crispy dosa with potato masala",90);

            seed(d,"Veg Burger",
                    "Burger with fresh vegetables",85);

            seed(d,"Paneer Roll",
                    "Paneer tikka roll",110);

            seed(d,"Cold Coffee",
                    "Chilled coffee",60);
        }

        private void seed(
                SQLiteDatabase d,String n,String desc,double price) {

            ContentValues v = new ContentValues();
            v.put("name",n);
            v.put("description",desc);
            v.put("price",price);
            v.put("active",1);

            d.insert("food",null,v);
        }

        public void onUpgrade(
                SQLiteDatabase d,int oldV,int newV) {}

        long createOrder(
                String customer,
                String payment,
                HashMap<Integer,Integer> cart) {

            SQLiteDatabase d = getWritableDatabase();
            double total = 0;

            for(Map.Entry<Integer,Integer> e : cart.entrySet()) {
                Cursor c = d.rawQuery(
                        "SELECT price FROM food WHERE id=?",
                        new String[]{""+e.getKey()});

                if(c.moveToFirst())
                    total += c.getDouble(0)*e.getValue();

                c.close();
            }

            ContentValues o = new ContentValues();
            o.put("customer",customer);
            o.put("total",total);
            o.put("payment",payment);
            o.put("status","Pending");

            o.put("created",
                    new SimpleDateFormat(
                    "dd-MM-yyyy HH:mm",
                    Locale.getDefault()).format(new Date()));

            long id = d.insert("orders",null,o);

            for(Map.Entry<Integer,Integer> e : cart.entrySet()) {
                Cursor c = d.rawQuery(
                        "SELECT price FROM food WHERE id=?",
                        new String[]{""+e.getKey()});

                double price = 0;

                if(c.moveToFirst())
                    price = c.getDouble(0);

                c.close();

                ContentValues item = new ContentValues();
                item.put("order_id",id);
                item.put("food_id",e.getKey());
                item.put("quantity",e.getValue());
                item.put("price",price);

                d.insert("order_items",null,item);
            }

            return id;
        }
    }
}

