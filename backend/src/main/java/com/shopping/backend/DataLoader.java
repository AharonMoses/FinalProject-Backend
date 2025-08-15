package com.shopping.backend;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.List;

@Configuration
public class DataLoader {

    @Bean
    CommandLineRunner seedItems(ItemRepository repo){
        return args -> {
            if (repo.count() > 0) return;

            repo.saveAll(List.of(
                    new Item("Helmet", "https://www.highnoteperformance.com/cdn/shop/files/Connor_Achieve_Orange_Matt_A.png?v=1720868540", 29.9, 12),
                    new Item("Sunglasses", "https://picsum.photos/seed/sun/300", 19.9, 8),
                    new Item("Backpack", "https://picsum.photos/seed/bag/300", 39.0, 15),
                    new Item("Notebook", "https://picsum.photos/seed/note/300", 4.5, 0),
                    new Item("Water Bottle", "https://picsum.photos/seed/bot/300", 9.9, 20),
                    new Item("Headphones", "https://picsum.photos/seed/hp/300", 49.0, 7),
                    new Item("USB-C Cable", "https://picsum.photos/seed/usb/300", 6.0, 30),
                    new Item("Mouse", "https://picsum.photos/seed/mouse/300", 15.0, 11),
                    new Item("Keyboard", "https://picsum.photos/seed/keyboard/300", 29.0, 5),
                    new Item("Charger", "https://picsum.photos/seed/charger/300", 18.0, 14)
            ));
        };
    }
}
