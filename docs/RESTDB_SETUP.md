# restdb.io Backend Setup

This app uses [restdb.io](https://restdb.io) as its backend — a hosted NoSQL database with an auto-generated REST API. The free tier is enough for all course needs.

**Every student sets up their OWN database.** We don't share credentials. This takes about 10 minutes.

---

## Step 1 — Create a restdb.io account

1. Go to [restdb.io](https://restdb.io) and click **Get started free**.
2. Sign up with email or GitHub OAuth.
3. Verify your email.

You'll land on the dashboard. On the free plan you get one database (which is all we need).

---

## Step 2 — Create the database

1. Click **Create database**.
2. Name it `kmp-catalog-journey-<yourname>` (must be globally unique — restdb uses this in the URL).
3. Region: pick the closest to you.
4. Skip the "starter data" — we'll seed it manually.

You'll see the empty database dashboard. Note your **database URL** at the top; it looks like:

```
https://kmp-catalog-journey-alex.restdb.io/rest/
```

**Save this URL — you'll paste it into `local.properties` later.**

---

## Step 3 — Create the `products` collection

Every branch from Week 1 onward uses this collection.

1. In the left sidebar, click **Collections → New Collection**.
2. Collection name: `products`.
3. Add these fields (click **+ Field** for each):

| Field name | Type | Required | Notes |
| :---- | :---- | :---- | :---- |
| `name` | Text | ✅ | Product display name |
| `description` | Text | ✅ | Enable "Long text" |
| `priceCents` | Number | ✅ | Integer only |
| `currency` | Text | ✅ | Default value: `"USD"` |
| `imageUrl` | Text | ✅ | URL to product image |
| `category` | Text | ✅ | Simple string like "electronics", "kitchen", "fitness" — used for `category:xxx` search from Week 2 |
| `inStock` | Boolean | ✅ | Default: `true` |
| `rating` | Number | ✅ | Decimal (0.0–5.0) — powers the "Top rated" sort from Week 2 |
| `stockCount` | Number | ⬜ optional | Integer. If present, drives the Week 2 State pattern: `0` = OutOfStock, `1..5` = LowStock (with a "Only N left" CTA), `>5` = InStock. If missing, the app falls back to the boolean `inStock` flag. |

`_id` and `createdAt` are added automatically by restdb — you don't need to configure them.

4. Click **Save** to create the collection.

---

## Step 4 — Create the `favorites` collection (Week 4+)

If you're only working on Weeks 1–3, **skip this** — the app doesn't touch favorites until Week 4.

Week 4 adds a Favorites tab. Every time the user taps a heart, the app writes locally
first (optimistic), then a WorkManager job pushes the change to restdb. If this collection
doesn't exist, restdb returns `404` — the app rolls the local write back and the heart goes
grey again. That's actually a good end-to-end demo of the rollback pattern, but for the
happy path you'll want the collection:

1. **Collections → New Collection** → name it `favorites`.
2. Add these fields:

| Field name | Type | Required | Notes |
| :---- | :---- | :---- | :---- |
| `productId` | Text | ✅ | The restdb `_id` of a row in the `products` collection |

3. Save.

> Why not a relation to `products`? Restdb's relation type would work, but we treat favorites
> as a lightweight audit log rather than a normalized relation — one string per row, no joins,
> deletes are `DELETE /favorites/{id}` by the restdb-generated `_id`. Optimistic-write rollback
> is easier to reason about with this simpler shape.

---

## Step 5 — Create the `orders` collection (Week 5+ — optional)

**Skip this for Weeks 1–5.** Week 5's Cart feature is **entirely local-first**: cart lines
live in the on-device Room database (`CartCache` / `CartEntity` / `CartDao`) and never touch
the network. Tapping "Checkout" today just clears the local cart. The `orders` collection
below only becomes relevant if you extend Cart with a server-backed checkout — either as
the Week 5 bonus task, or in a later week.

1. **Collections → New Collection** → name it `orders`.
2. Add these fields:

| Field name | Type | Required | Notes |
| :---- | :---- | :---- | :---- |
| `deviceId` | Text | ✅ | Anonymous ID stored on the client |
| `items` | **json** (under "Custom types") | ✅ | Line items array — see shape below |
| `status` | Text | ✅ | Default: `"active"` |

3. For the `items` field, pick the **`json`** type (Custom types section in the field dialog). We store the array shape ourselves rather than model it as a child collection — it keeps the schema simple, and lets us snapshot the price per line item so historical orders don't shift when product prices change later.

   Each element in the `items` JSON array looks like:

   ```json
   {
     "productId": "6820aa11ccddeeff00112233",
     "quantity": 2,
     "priceCentsAtTime": 12999
   }
   ```

4. Save.

> Why not restdb's "child collection" (relations) for `items`? Restdb's relations shine when you need to query orders by *any* item's `productId` server-side. The Cart feature aggregates client-side (Room + `CartCache` locally), so the query pressure lives on-device — a plain `json` blob is the simpler shape when you do wire up the sync.

---

## Step 6 — Get your API key

1. In the sidebar, click **Settings → API**.
2. You'll see two keys: **Read-only** and **Full access**.
3. Click **Generate** next to **Full access** (create one if none exists).
4. **Copy the key.** You'll paste it into `local.properties`.

⚠️ Treat this key like a password. Do not commit it to git. Do not share it publicly. If you accidentally push it, regenerate immediately.

---

## Step 7 — Configure the app

1. In the repo root, copy the template:
   ```bash
   cp local.properties.template local.properties
   ```

2. Edit `local.properties`:
   ```properties
   sdk.dir=/Users/YOUR_USERNAME/Library/Android/sdk

   restdb.baseUrl=https://kmp-catalog-journey-alex.restdb.io/rest/
   restdb.apiKey=paste-your-full-access-key-here
   ```

3. Verify `local.properties` is in `.gitignore` (it already is — but double-check).

---

## Step 8 — Seed some sample products

You need at least a few products to see anything in the app.

### Option A — Manual seeding (fastest for 5-10 products)

1. In restdb dashboard, click the `products` collection.
2. Click **+ New Record**.
3. Fill in the fields:
   ```
   name:        Sample Widget
   description: A widget that widgets things.
   priceCents:  999
   currency:    USD
   imageUrl:    https://picsum.photos/400/400?random=1
   category:    gadgets
   inStock:     true
   rating:      4.5
   ```
4. Save. Repeat for 5–10 products with varied categories and prices.

### Option B — Import from a JSON file (best for 20+ products)

1. Grab the seed file below and save it as `seed-products.json`:

   ```json
   [
     {
       "name": "Wireless Earbuds Pro",
       "description": "Active noise cancellation, 30-hour battery.",
       "priceCents": 12999,
       "currency": "USD",
       "imageUrl": "https://picsum.photos/seed/earbuds/400/400",
       "category": "electronics",
       "inStock": true,
       "rating": 4.5
     },
     {
       "name": "Smart Water Bottle",
       "description": "Tracks hydration and reminds you to drink.",
       "priceCents": 4999,
       "currency": "USD",
       "imageUrl": "https://picsum.photos/seed/bottle/400/400",
       "category": "lifestyle",
       "inStock": true,
       "rating": 4.2
     },
     {
       "name": "Mechanical Keyboard",
       "description": "RGB backlit, hot-swappable switches.",
       "priceCents": 14900,
       "currency": "USD",
       "imageUrl": "https://picsum.photos/seed/keyboard/400/400",
       "category": "electronics",
       "inStock": false,
       "rating": 4.8
     },
     {
       "name": "Yoga Mat Premium",
       "description": "6mm thickness, non-slip surface.",
       "priceCents": 3999,
       "currency": "USD",
       "imageUrl": "https://picsum.photos/seed/yoga/400/400",
       "category": "fitness",
       "inStock": true,
       "rating": 4.6
     },
     {
       "name": "Cold Brew Coffee Maker",
       "description": "1.5L capacity, borosilicate glass.",
       "priceCents": 3499,
       "currency": "USD",
       "imageUrl": "https://picsum.photos/seed/coffee/400/400",
       "category": "kitchen",
       "inStock": true,
       "rating": 4.4
     },
     {
       "name": "Portable SSD 1TB",
       "description": "USB-C, 1050 MB/s read speeds.",
       "priceCents": 8999,
       "currency": "USD",
       "imageUrl": "https://picsum.photos/seed/ssd/400/400",
       "category": "electronics",
       "inStock": true,
       "rating": 4.7
     },
     {
       "name": "Standing Desk Converter",
       "description": "Adjustable height, keyboard tray.",
       "priceCents": 24999,
       "currency": "USD",
       "imageUrl": "https://picsum.photos/seed/desk/400/400",
       "category": "office",
       "inStock": true,
       "rating": 4.3
     },
     {
       "name": "Bamboo Cutting Board",
       "description": "Large, with juice groove.",
       "priceCents": 2499,
       "currency": "USD",
       "imageUrl": "https://picsum.photos/seed/board/400/400",
       "category": "kitchen",
       "inStock": true,
       "rating": 4.1
     },
     {
       "name": "Fitness Tracker Watch",
       "description": "Heart rate, GPS, 7-day battery.",
       "priceCents": 9999,
       "currency": "USD",
       "imageUrl": "https://picsum.photos/seed/watch/400/400",
       "category": "electronics",
       "inStock": true,
       "rating": 4.4
     },
     {
       "name": "Weighted Blanket",
       "description": "15 lbs, glass beads, cotton cover.",
       "priceCents": 6999,
       "currency": "USD",
       "imageUrl": "https://picsum.photos/seed/blanket/400/400",
       "category": "lifestyle",
       "inStock": false,
       "rating": 4.6
     }
   ]
   ```

2. In restdb dashboard, click the `products` collection → **Import** → upload the JSON file.
3. Confirm the field mapping — restdb auto-detects each field.
4. Click **Import**. You should see the 10 products appear.

### Option C — Via the API (curl script — best for automation)

If you want to script the seed for reproducibility:

```bash
curl -X POST "https://YOUR_DB_NAME.restdb.io/rest/products" \
  -H "Content-Type: application/json" \
  -H "x-apikey: YOUR_FULL_ACCESS_KEY" \
  -d @seed-products.json
```

The `-d @seed-products.json` sends the entire array in one request. restdb accepts array bodies for bulk insert.

---

## Step 9 — Verify the API works

Test one endpoint from your terminal:

```bash
curl "https://YOUR_DB_NAME.restdb.io/rest/products" \
  -H "x-apikey: YOUR_FULL_ACCESS_KEY"
```

You should see a JSON array of your products. If you get:
- `401 Unauthorized` → API key is wrong. Regenerate and retry.
- `404 Not Found` → collection name mismatch. Check `products` is spelled correctly.
- `[]` (empty array) → the collection exists but is empty. Seed some data.

Once this returns your products, the app is ready to run.

---

## Common issues

### "I get 429 Rate Limit responses"
Free tier has request limits. If you're testing intensively, use the app's cache — it should be reading from cache 90% of the time. If you hit limits during development, restdb resets the counter every hour.

### "My images don't load"
`https://picsum.photos/seed/...` returns real placeholder images. If they don't load, check your network. For your own products, host images on any public URL (Imgur, S3, GitHub raw content).

### "The app can't reach restdb.io"
- Check your device is on the same network as your dev machine (for local emulator: `10.0.2.2` maps to localhost, but you don't need that here since restdb is public).
- Check `local.properties` has no typos in `baseUrl`.
- The URL MUST end with `/rest/` (trailing slash matters for Retrofit).

### "I want to reset the database"
In restdb dashboard, click the collection → **Settings → Danger Zone → Delete all records**. Then re-seed.

### "How much does the paid plan cost?"
Free tier limits: 2500 records per collection, 100 requests/minute, 500 MB storage. For a course project, you'll never hit these. Paid plans start at $15/mo if you want more — you don't need it.

---

## What's next

Once your `products` collection is seeded and the curl test works, you're ready to check out a code branch:

```bash
git checkout week-01-feature-design
./gradlew installDebug
```

The Product List screen will fetch from your database on first load.

---

*Questions? Ping the Discord channel — this doc is a living reference and I'll update it based on what students hit.*
