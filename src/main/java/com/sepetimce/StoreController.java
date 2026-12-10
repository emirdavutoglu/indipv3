package com.sepetimce;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/magazalar")
public class StoreController {

    private final StoreRepository storeRepository;

    private final ProductOfferRepository offerRepository;

    public StoreController(StoreRepository storeRepository,
                           ProductOfferRepository offerRepository) {
        this.offerRepository = offerRepository;
        this.storeRepository = storeRepository;
    }

    @GetMapping
    public List<Store> getStores() {
        return storeRepository.findAll();
    }

    @PostMapping
    public Store addStore(@RequestBody Store store) {
        return storeRepository.save(store);
    }
    @DeleteMapping("/{id}")
    public void deleteStore(@PathVariable Long id) {
        if (offerRepository.existsByStore_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Mağazaya bağlı teklif var. Önce teklifleri silin.");
        }
        storeRepository.deleteById(id);
    }
}
