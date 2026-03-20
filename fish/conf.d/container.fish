if test -f /run/.containerenv
    set -l container (string match -r 'name="([^"]+)"' < /run/.containerenv)[2]

    if type -q hostnamectl; and set -l host (hostnamectl --static 2>/dev/null); and test -n "$host"
        # Find common prefix length
        set -l prefix_len 0
        set -l max (math "min "(string length -- $container)", "(string length -- $host))
        for i in (seq 1 $max)
            if test (string sub -s $i -l 1 -- $container) = (string sub -s $i -l 1 -- $host)
                set prefix_len $i
            else
                break
            end
        end

        set -g __spark_container_prefix (string sub -s 1 -l $prefix_len -- $container)
        set -g __spark_container_suffix (string sub -s (math $prefix_len + 1) -- $container)
    else
        set -g __spark_container_suffix $container
    end
end
