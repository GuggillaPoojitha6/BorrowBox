package com.borrowbox.controller;

import com.borrowbox.dto.ApiResponse;
import com.borrowbox.dto.ProductDtos;
import com.borrowbox.service.FavouriteService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/favourites", "/api/favorites"})
public class FavouriteController {

    private final FavouriteService favouriteService;

    public FavouriteController(FavouriteService favouriteService) {
        this.favouriteService = favouriteService;
    }

    @PostMapping("/{productId}")
    public ResponseEntity<ApiResponse<Void>> addFavourite(@PathVariable Long productId) {
        favouriteService.addFavourite(productId);
        return ResponseEntity.ok(ApiResponse.ok("Added to favorites", null));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<ApiResponse<Void>> removeFavourite(@PathVariable Long productId) {
        favouriteService.removeFavourite(productId);
        return ResponseEntity.ok(ApiResponse.ok("Removed from favorites", null));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductDtos.ProductDto>>> getFavourites() {
        return ResponseEntity.ok(ApiResponse.ok(favouriteService.getMyFavourites()));
    }
}
