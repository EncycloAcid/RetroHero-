# RetroHero link relay

Lets two phones link (Game Boy, GBA and DS trades and battles) over the internet with a short
room code. It runs on **your own** free Cloudflare account; nobody else's server is involved.

The relay just pairs two phones by code and passes their link data back and forth. It
doesn't store anything and can't see your games.

## Deploy from your phone (GitHub Actions)

1. Sign in at [dash.cloudflare.com](https://dash.cloudflare.com) (free account).
2. **Account ID:** open *Workers & Pages* and copy the Account ID shown on the right.
3. **API token:** *My Profile → API Tokens → Create Token → "Edit Cloudflare Workers"* template →
   Continue → Create. Copy the token.
4. On GitHub, open this repo → *Settings → Secrets and variables → Actions* → *New repository secret*:
   - `CLOUDFLARE_API_TOKEN` = the token
   - `CLOUDFLARE_ACCOUNT_ID` = the account ID
5. *Actions → Deploy link relay → Run workflow*. When it finishes, its summary shows the relay
   address, like `https://retrohero-relay.<you>.workers.dev`.
6. Optional but handy: under *Settings → Secrets and variables → Actions → Variables*, add
   `RH_LINK_RELAY` with that address. Every APK built after that has the relay filled in, so you
   and your friends only ever type room codes.

Without step 6, paste the address once in *Wireless → Play over the internet*. A friend can
also just paste your invite, which carries the address.

## Deploy from a computer

```sh
cd relay
npm install
npx wrangler login
npx wrangler deploy
```

## Test it locally

```sh
npx wrangler dev --port 8799 &
node test/relay.test.mjs
```

## Optional key

Anyone who knows the address could use your relay's free allowance. To lock it, set a secret
(`npx wrangler secret put RELAY_KEY`) and use the address with `?key=<your key>` on the end in
the app.

## Free tier

Durable Objects are on Cloudflare's Workers Free plan: 100,000 requests a day, and incoming
WebSocket messages count at 20 to 1. Rooms cost nothing while idle (WebSocket hibernation).
Pokémon trades use very little. Long GBA link sessions send packets every frame, so a few
hours of GBA play a day fits comfortably.
