package com.sapient.hffmerchantservice.config;

import com.sapient.hffmerchantservice.model.Address;
import com.sapient.hffmerchantservice.model.Product;
import com.sapient.hffmerchantservice.model.Restaurant;
import com.sapient.hffmerchantservice.repo.ProductRepository;
import com.sapient.hffmerchantservice.repo.RestaurantRepository;
import com.sapient.hffmerchantservice.service.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;

/**
 * Fills an empty database with a few restaurants so the app is usable right after "docker compose up".
 * Owner ids match the demo merchant accounts seeded by hff-auth-service (merchant1@hff.local ...).
 * Demo restaurants are open 24 hours (opensAt == closesAt) so ordering works at any time of day.
 * Disable with SEED_DEMO_DATA=false.
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final RestaurantRepository restaurants;
    private final ProductRepository products;

    public DemoDataSeeder(RestaurantRepository restaurants, ProductRepository products) {
        this.restaurants = restaurants;
        this.products = products;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (restaurants.count() > 0) {
            return;
        }
        Restaurant biryani = restaurant("demo-merchant-1", "Biryani Bliss", "Biryani",
                "Slow-cooked dum biryanis in the Hyderabadi style.", "Bengaluru", "Karnataka", "560034", 0, 0);
        item(biryani, "Chicken Dum Biryani", "Biryani", "289", false);
        item(biryani, "Mutton Biryani", "Biryani", "359", false);
        item(biryani, "Veg Dum Biryani", "Biryani", "219", true);
        item(biryani, "Egg Biryani", "Biryani", "239", false);
        item(biryani, "Mirchi ka Salan", "Sides", "79", true);

        Restaurant dosa = restaurant("demo-merchant-2", "Dosa Corner", "South Indian",
                "Crisp dosas, soft idlis and filter coffee.", "Bengaluru", "Karnataka", "560011", 0, 0);
        item(dosa, "Masala Dosa", "Dosa", "99", true);
        item(dosa, "Ghee Roast Dosa", "Dosa", "129", true);
        item(dosa, "Idli Vada", "Breakfast", "79", true);
        item(dosa, "Filter Coffee", "Beverages", "39", true);

        Restaurant pizza = restaurant("demo-merchant-3", "Slice of Mumbai", "Pizza",
                "Wood-fired pizzas with desi toppings.", "Mumbai", "Maharashtra", "400050", 0, 0);
        item(pizza, "Margherita Pizza", "Pizza", "249", true);
        item(pizza, "Paneer Tikka Pizza", "Pizza", "329", true);
        item(pizza, "Chicken Pepperoni Pizza", "Pizza", "389", false);
        item(pizza, "Garlic Bread", "Sides", "129", true);

        Restaurant vada = restaurant("demo-merchant-4", "Vada Pav Express", "Street Food",
                "Mumbai street food, fast.", "Mumbai", "Maharashtra", "400001", 0, 0);
        item(vada, "Vada Pav", "Snacks", "35", true);
        item(vada, "Pav Bhaji", "Mains", "139", true);
        item(vada, "Veg Biryani", "Rice", "179", true);

        Restaurant punjab = restaurant("demo-merchant-5", "Punjab Da Dhaba", "North Indian",
                "Butter chicken, dal makhani and tandoori breads.", "Delhi", "Delhi", "110001", 0, 0);
        item(punjab, "Butter Chicken", "Mains", "349", false);
        item(punjab, "Dal Makhani", "Mains", "249", true);
        item(punjab, "Butter Naan", "Breads", "59", true);
        item(punjab, "Chicken Biryani", "Rice", "299", false);

        Restaurant momo = restaurant("demo-merchant-6", "Momo Magic", "Tibetan",
                "Steamed and fried momos with fiery chutney.", "Delhi", "Delhi", "110017", 0, 0);
        item(momo, "Veg Steamed Momos", "Momos", "119", true);
        item(momo, "Chicken Fried Momos", "Momos", "159", false);
        item(momo, "Thukpa", "Soups", "179", false);

        log.info("Seeded demo restaurants and menus");
    }

    private Restaurant restaurant(String ownerId, String name, String category, String description,
                                  String city, String state, String pin, int opens, int closes) {
        Restaurant r = new Restaurant();
        r.setOwnerId(ownerId);
        r.setName(name);
        r.setCategory(category);
        r.setDescription(description);
        r.setEmail(ownerId.replace("demo-merchant-", "merchant") + "@hff.local");
        r.setPhoneNumber("9876543210");
        r.setGstNo("29ABCDE1234F1Z5");
        r.setAddress(new Address("1 Demo Street", city, state, pin));
        r.setCityKey(Text.cityKey(city));
        r.setOpensAt(LocalTime.of(opens, 0));
        r.setClosesAt(LocalTime.of(closes, 0));
        r.setCreatedAt(Instant.now());
        r.setUpdatedAt(Instant.now());
        return restaurants.save(r);
    }

    private void item(Restaurant r, String name, String category, String price, boolean veg) {
        Product p = new Product();
        p.setRestaurantId(r.getId());
        p.setName(name);
        p.setCategory(category);
        p.setDescription("");
        p.setPrice(new BigDecimal(price));
        p.setVeg(veg);
        p.setAvailable(true);
        p.setCreatedAt(Instant.now());
        p.setUpdatedAt(Instant.now());
        products.save(p);
    }
}
