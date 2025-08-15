package com.shopping.backend;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;



@RestController
@RequestMapping("/api/users/{userId}/orders")
public class OrderController {
    private final OrderRepository orderRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    public OrderController(OrderRepository orderRepository,
                           ItemRepository itemRepository,
                           UserRepository userRepository){
        this.orderRepository = orderRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    private void requireUser(Long userId){
        if (!userRepository.existsById(userId)){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required");
        }
    }

    private double sumPrices(List<Item> items){
        return items.stream().mapToDouble(Item::getPrice).sum();
    }

    @GetMapping
    public List<Order> listUserOrders(@PathVariable Long userId){
        requireUser(userId);
        return orderRepository.findByUserIdOrderByStatusDescOrderDateDesc(userId);
    }


    @GetMapping("/{orderId}")
    public Order getOrder(@PathVariable Long userId, @PathVariable Long orderId){
        requireUser(userId);
        Order o = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        if (!o.getUserId().equals(userId)){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Order does not belong to user");
        }
        return o;
    }


    @Transactional
    @PostMapping("/temp/items/{itemId}")
    public Order addItemToTemp(@PathVariable Long userId, @PathVariable Long itemId) {
        requireUser(userId);

        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found"));

        if (item.getStock() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Item out of stock");
        }

        Order temp = orderRepository.findByUserIdAndStatus(userId, Order.OrderStatus.TEMP)
                .orElseGet(() -> {
                    Order o = new Order();
                    o.setUserId(userId);
                    o.setStatus(Order.OrderStatus.TEMP);
                    o.setOrderDate(LocalDateTime.now());
                    o.setItems(new ArrayList<>());
                    o.setTotalPrice(0.0);
                    return o;
                });

        boolean already = temp.getItems().stream().anyMatch(i -> i.getId().equals(item.getId()));
        if (already) throw new ResponseStatusException(HttpStatus.CONFLICT, "Item already in temp order");

        temp.getItems().add(item);
        temp.setTotalPrice(sumPrices(temp.getItems()));
        return orderRepository.save(temp);
    }


    @Transactional
    @DeleteMapping("/temp/items/{itemId}")
    public ResponseEntity<Void> removeItemFromTemp(@PathVariable Long userId, @PathVariable Long itemId) {
        requireUser(userId);
        Order temp = orderRepository.findByUserIdAndStatus(userId, Order.OrderStatus.TEMP)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Temp order not found"));

        boolean removed = temp.getItems().removeIf(i -> i.getId().equals(itemId));
        if (!removed) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not in temp order");

        if (temp.getItems().isEmpty()) {
            orderRepository.delete(temp);
            return ResponseEntity.noContent().build();
        }
        temp.setTotalPrice(sumPrices(temp.getItems()));
        orderRepository.save(temp);
        return ResponseEntity.noContent().build();
    }

    @Transactional
    @PostMapping("/temp/close")
    public Order closeTemp(@PathVariable Long userId, @RequestBody(required = false) CloseRequest body) {
        requireUser(userId);
        Order temp = orderRepository.findByUserIdAndStatus(userId, Order.OrderStatus.TEMP)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Temp order not found"));

        if (temp.getItems() == null || temp.getItems().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Temp order is empty");
        }

        Map<Long, Integer> qtyMap = new HashMap<>();
        if (body != null && body.quantities != null) {
            for (ItemQty q : body.quantities) {
                if (q != null && q.itemId != null && q.qty != null) {
                    qtyMap.put(q.itemId, Math.max(1, q.qty));
                }
            }
        }


        for (Item it : temp.getItems()) {
            int qty = Math.max(1, qtyMap.getOrDefault(it.getId(), 1));
            if (it.getStock() < qty) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Not enough stock for: " + it.getName()
                );
            }
        }


        double total = 0.0;
        for (Item it : temp.getItems()) {
            int qty = Math.max(1, qtyMap.getOrDefault(it.getId(), 1));
            it.setStock(it.getStock() - qty);
            itemRepository.save(it);
            double price = it.getPrice() != null ? it.getPrice() : 0.0;
            total += price * qty;
        }


        if (body != null) {
            if (body.shippingCountry != null) temp.setShippingCountry(body.shippingCountry);
            if (body.shippingCity != null) temp.setShippingCity(body.shippingCity);
        }

        temp.setTotalPrice(total);
        temp.setStatus(Order.OrderStatus.CLOSE);
        return orderRepository.save(temp);
    }


    public static class ItemQty {
        public Long itemId;
        public Integer qty;
    }

    public static class CloseRequest {
        public String shippingCountry;
        public String shippingCity;
        public List<ItemQty> quantities;
    }
}
