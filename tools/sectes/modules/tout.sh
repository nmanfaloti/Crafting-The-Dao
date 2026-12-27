cd /tmp/modules
run(){ python3 moteur.py $1 $2 $3 > sim_$1.log 2>&1; }
run montagne mont_hua ${S1:-5} & run plaine mont_hua ${S2:-8} & run lac lotus_eau ${S3:-12} & wait
for k in montagne plaine lac; do for j in 4 20 45 100; do echo $k $j $([ $k = montagne ] || [ $j = 100 ] && echo --mesh); done; done | xargs -P 4 -L 1 sh -c 'timeout 58 python3 monde.py "$@" > w_$1$2.log 2>&1' _
grep -h modules sim_*.log | cut -c1-90; grep -h jour w_*.log; grep -L jour w_*.log | xargs -r tail -n 3
