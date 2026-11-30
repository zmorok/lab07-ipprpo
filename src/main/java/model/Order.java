package model;

import java.util.Date;
import java.util.List;

public class Order {
    public int id;
    public int idCustomer;
    public List<Dish> orderedDishes;
    public double dishesPrice = 0;
    public double deliveryCost = 0;
    public double price = 0;
    public boolean promoApplied = false;
    public String promoCode;
    public Date orderedDate;

    public Order(int id, int idCustomer, List<Dish> orderedDishes) {
        this(id, idCustomer, orderedDishes, 0.0);
    }

    public Order(int id, int idCustomer, List<Dish> orderedDishes, double deliveryCost) {
        this.id = id;
        this.idCustomer = idCustomer;
        this.orderedDishes = orderedDishes;
        this.deliveryCost = deliveryCost;

        if (orderedDishes != null) {
            for (Dish dish : orderedDishes) {
                this.dishesPrice += dish.price;
            }
        }

        this.price = this.dishesPrice + this.deliveryCost;
        this.orderedDate = new Date();
    }
}
