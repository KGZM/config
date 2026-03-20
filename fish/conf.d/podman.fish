if type -q podman
    abbr -a prun 'podman run --log-driver=none --rm -it'
end
