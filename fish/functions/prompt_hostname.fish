function prompt_hostname --description 'short hostname for the prompt, container-aware'
    if set -q fake_hostname
        echo $fake_hostname
    else if set -q __spark_container_suffix
        echo -n -s $__spark_container_prefix (set_color brmagenta) $__spark_container_suffix (set_color $fish_color_host)
    else
        string replace -r -- "\..*" "" $hostname
    end
end
