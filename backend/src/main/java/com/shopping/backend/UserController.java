package com.shopping.backend;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;


@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final FavoriteRepository favoriteRepository;
    private final OrderRepository orderRepository;

    public UserController(UserRepository userRepository, FavoriteRepository favoriteRepository, OrderRepository orderRepository){
        this.userRepository = userRepository;
        this.favoriteRepository = favoriteRepository;
        this.orderRepository = orderRepository;
    }

    @GetMapping("/{id}")
    public User getById(@PathVariable Long id){
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @PostMapping("/signup")
    public User signup(@RequestBody User user){
        if(user.getEmail() == null || user.getEmail().isBlank()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
        }
        if (user.getPassword()==null || user.getPassword().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is required");
        if (userRepository.existsByEmail(user.getEmail())){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exist");
        }
        return userRepository.save(user);
    }

    @PostMapping("/login")
    public User login(@RequestBody User loginRequest){
        if (loginRequest.getEmail() == null || loginRequest.getEmail().isBlank()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
        }
        User u = userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (loginRequest.getPassword()==null || !loginRequest.getPassword().equals(u.getPassword()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        return u;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteUser(@PathVariable Long id){
        if (!userRepository.existsById(id))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        favoriteRepository.deleteByUserId(id);
        orderRepository.deleteByUserId(id);
        userRepository.deleteById(id);
    }
}