FROM python:3.13-slim
WORKDIR /srv/bridge
COPY --chown=65532:65532 server.py planner.py mcp_tools.py ./
USER 65532:65532
ENV BRIDGE_BIND=0.0.0.0 BRIDGE_PORT=8000
EXPOSE 8000
CMD ["python", "-B", "server.py"]
