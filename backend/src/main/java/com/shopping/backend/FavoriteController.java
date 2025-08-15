package com.shopping.backend;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/users/{userId}/favorites")
public class FavoriteController {

    private final FavoriteRepository favoriteRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    public FavoriteController(FavoriteRepository favoriteRepository,
                              ItemRepository itemRepository,
                              UserRepository userRepository) {
        this.favoriteRepository = favoriteRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    private void requireUser(Long userId){
        if (!userRepository.existsById(userId)){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required");
        }
    }

    @GetMapping
    public List<Item> list(@PathVariable Long userId){
        requireUser(userId);
        return favoriteRepository.findByUserId(userId)
                .stream().map(Favorite::getItem).toList();
    }

    @PostMapping("/{itemId}")
    public Item add(@PathVariable Long userId, @PathVariable Long itemId){
        requireUser(userId);
        if (favoriteRepository.existsByUserIdAndItem_Id(userId, itemId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already in favorites");
        }
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found"));
        favoriteRepository.save(new Favorite(userId, item));
        return item;
    }

    @DeleteMapping("/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long userId, @PathVariable Long itemId){
        requireUser(userId);
        Favorite fav = favoriteRepository.findByUserIdAndItem_Id(userId, itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Favorite not found"));
        favoriteRepository.delete(fav);
    }
}
