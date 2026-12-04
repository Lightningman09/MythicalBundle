# MythicalBundle

A bundle that holds passive items like the Mythical Soul and Mythical Feather. Their effects
still work while they're inside, so they don't take up inventory slots.

Right-click the bundle (in hand or in your inventory) to open it. Only items listed in
`allowed-items` in `config.yml` can go in.

## Commands
- `/mbundle give <player> [amount]`
- `/mbundle reload`

## Making other plugins see bundled items
A bundle stores the ids of the items inside it (by `customitems:id` or `nexo:id`) as a
comma separated string under the `mythicalbundle:ids` tag. Where a plugin checks the
inventory for an item, it also checks that tag:

```java
NamespacedKey key = new NamespacedKey("mythicalbundle", "ids");
String ids = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
boolean inBundle = ids != null && List.of(ids.split(",")).contains("mythical_soul");
```

No dependency on this plugin is needed. With it as a dependency, `Bundles.has(player, id)`
does the same check over the whole inventory.
