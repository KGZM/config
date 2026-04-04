# syntax=docker/dockerfile:1

## ── base ────────────────────────────────────────────────────────────────────
## Standard loadout. Shared by all builder stages so the dnf install is
## paid once and cached independently of plugin installation.
FROM registry.fedoraproject.org/fedora:43 AS base

RUN dnf install -y --setopt=install_weak_deps=False \
        curl \
        git \
        fish \
        rsync \
        emacs-nox \
        neovim \
        sudo \
        libatomic \
        tini \
    && dnf clean all

RUN curl https://mise.run | sh
ENV PATH="/root/.local/bin:$PATH"

## ── paur-test ───────────────────────────────────────────────────────────────
## Minimal environment for running the paur test suite.
## The config repo is bind-mounted at /repo at runtime; not baked in.
##
##   podman build --target paur-test -t paur-test .
##   podman run --rm -v $(pwd):/repo:z paur-test
FROM base AS paur-test

ARG BB_VERSION=1.12.196
ARG TARGETARCH
RUN BB_ARCH=$(case "$TARGETARCH" in arm64) echo aarch64;; *) echo amd64;; esac) \
    && curl -sLO "https://github.com/babashka/babashka/releases/download/v${BB_VERSION}/babashka-${BB_VERSION}-linux-${BB_ARCH}-static.tar.gz" \
    && tar xzf "babashka-${BB_VERSION}-linux-${BB_ARCH}-static.tar.gz" -C /usr/local/bin bb \
    && rm "babashka-${BB_VERSION}-linux-${BB_ARCH}-static.tar.gz" \
    && dnf install -y --setopt=install_weak_deps=False python3 diffutils \
    && dnf clean all

ENTRYPOINT ["/repo/test/run.sh"]

## ── paur-builder ────────────────────────────────────────────────────────────
## Runs paur to deploy configs into /bundle.
FROM base AS paur-builder

COPY . /opt/config
WORKDIR /opt/config

RUN mkdir /bundle
ENV HOME=/bundle
RUN mise trust \
    && mise install \
    && mise exec -- /opt/config/paur/paur up vcs/git fish mise nvim emacs xdg-dirs

## ── doom-builder ────────────────────────────────────────────────────────────
## TODO: re-enable once init.el is slimmed down for container use.
## Installs Doom Emacs packages into a synthetic home, cached behind
## packages.el. Rebuild only when packages.el changes.
## FROM base AS doom-builder
##
## RUN git clone --depth 1 https://github.com/doomemacs/doomemacs /build/.config/emacs
##
## COPY emacs/doom/init.el     /build/.config/doom/
## COPY emacs/doom/packages.el /build/.config/doom/
##
## RUN HOME=/build /build/.config/emacs/bin/doom install \
##         --force \
##         --no-env \
##         --no-hooks

## ── lazy-builder ────────────────────────────────────────────────────────────
## Installs LazyVim plugins into a synthetic home, cached behind
## lazy-lock.json. Rebuild only when the lockfile changes.
FROM base AS lazy-builder

## TODO: copy nvim config + lockfile, run headless lazy restore
## COPY nvim/ /build/.config/nvim/
## RUN HOME=/build nvim --headless "+Lazy! restore" +qa

## ── runtime ─────────────────────────────────────────────────────────────────
FROM base

ARG USERNAME=user
ARG HOSTNAME=dev

RUN mkdir -p /var/home \
    && rm -rf /home \
    && ln -s /var/home /home \
    && useradd -m -s /usr/bin/fish $USERNAME \
    && echo "$HOSTNAME" > /etc/hostname \
    && echo "$USERNAME ALL=(ALL) NOPASSWD: ALL" > /etc/sudoers.d/$USERNAME

COPY --from=paur-builder /root/.local/bin/mise /usr/local/bin/mise
COPY --chown=$USERNAME:$USERNAME --from=paur-builder /bundle /home/$USERNAME/

## TODO: restore once doom-builder is re-enabled.
## COPY --from=doom-builder /build/.config/emacs/.local /opt/bootstrap/doom
## COPY --from=lazy-builder /build/.local/share/nvim    /opt/bootstrap/nvim

## ── WezTerm mux server (binaries extracted from COPR RPM, no install) ───────
## Download the nightly RPM, pull out just the two binaries we need, discard
## everything else. No package-level install → no GUI lib deps dragged in.
## If the binaries fail at runtime due to missing .so deps we'll see a clear
## error and can add targeted dnf install for those libs then.
RUN set -eux; \
    printf '[wezterm-nightly]\nname=wezterm-nightly\nbaseurl=https://download.copr.fedorainfracloud.org/results/wezfurlong/wezterm-nightly/fedora-$releasever-$basearch/\ngpgcheck=1\ngpgkey=https://download.copr.fedorainfracloud.org/results/wezfurlong/wezterm-nightly/pubkey.gpg\nenabled=1\n' \
        > /etc/yum.repos.d/wezterm-nightly.repo; \
    cd /tmp; \
    dnf download --arch "$(rpm --eval '%{_arch}')" wezterm; \
    rpm2cpio wezterm-*.rpm | cpio -idm --quiet \
        './usr/bin/wezterm-mux-server' \
        './usr/bin/wezterm'; \
    install -Dm755 usr/bin/wezterm-mux-server /usr/local/bin/wezterm-mux-server; \
    install -Dm755 usr/bin/wezterm /usr/local/bin/wezterm; \
    cd /; rm -rf /tmp/wezterm* /etc/yum.repos.d/wezterm-nightly.repo; \
    dnf clean all

USER $USERNAME

## Install tools declared in mise config (deployed by paur into ~/config/mise/).
## Exclude AI CLIs and their node runtime — too large for a container image,
## install on demand if needed.
ENV MISE_DISABLE_TOOLS=claude,gemini-cli,node
RUN mise install bat delta fd fzf glow jj jq numbat usage yazi zellij zoxide

ENTRYPOINT ["tini", "--"]
CMD ["wezterm-mux-server", "--daemonize=false"]
