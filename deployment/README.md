# FRUGO home server deployment

This deployment is separate from the development `compose.yaml`. It builds the backend and frontend from the two Git repositories, runs PostgreSQL with persistent data, and serves the frontend and API on port 80.

## First setup on the server

Clone both repositories as sibling folders under `~/frugo`:

```bash
mkdir -p ~/frugo
cd ~/frugo
git clone https://github.com/DominikLulak/frugo-BE.git
git clone https://github.com/DominikLulak/frugo-backoffice-FE.git
cd ~/frugo/frugo-BE
cp deployment/server.env.example .env
nano .env
```

Replace the database password and JWT secret with private random values. For example, generate each value with `openssl rand -base64 48` and paste it into `.env`. Keep this file private; it is ignored by Git.

Build and start all services:

```bash
docker compose -f compose.server.yaml up -d --build
```

Open `http://192.168.1.52` from a device on the home network. PostgreSQL and the backend are not published as host ports; only the frontend web server is exposed on port 80. The frontend proxies `/api` requests to the backend within the Compose network.

On the first start, PostgreSQL imports `database/01_schema.sql` and `database/02_seed.sql` into the persistent volume. The seed includes the default `GOD` account with password `password`; change it after the first login. The SQL initialization scripts only run when the database volume is empty.

## Updating from GitHub

From any directory, run:

```bash
bash ~/frugo/frugo-BE/deployment/update-server.sh
```

The script first checks that both checkouts are clean, then fast-forward pulls their current branches and rebuilds/restarts the Compose services. It stops if either checkout has local changes.

## Useful commands

```bash
cd ~/frugo/frugo-BE
docker compose -f compose.server.yaml ps
docker compose -f compose.server.yaml logs -f backend
docker compose -f compose.server.yaml down
```

`docker compose down` stops the services but preserves the PostgreSQL volume. Do not add `-v` unless you intend to delete the database data.
